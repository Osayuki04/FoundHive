package com.foundhive.listener;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.foundhive.config.EmailProperties;
import com.foundhive.config.SecurityProperties;
import com.foundhive.email.EmailSender;
import com.foundhive.event.ClaimDecided;
import com.foundhive.event.ClaimExpired;
import com.foundhive.event.InstitutionSignedUp;
import com.foundhive.event.ItemsBecameOverdue;
import com.foundhive.event.LoginCodeRequested;
import com.foundhive.event.PossibleMatchFound;
import com.foundhive.event.StaffInvited;
import com.foundhive.event.VerificationEmailRequested;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends the emails, but only once the change is safely saved.
 *
 * <p>{@code @TransactionalEventListener(phase = AFTER_COMMIT)} means: "wait until the database has
 * really saved everything, then run me". If the save fails and is rolled back, no email goes out.
 * That matters because an email can't be taken back: we must never send "welcome!" for an account
 * that doesn't exist.
 *
 * <p>If sending fails (the mail server is down), the account is already saved. We log the problem
 * and carry on: the person can ask for a new link.
 */
@Component
public class EmailListener {

    private static final Logger log = LoggerFactory.getLogger(EmailListener.class);

    /** Lesson 12: dates in emails, written the way people in the UK read them. */
    private static final DateTimeFormatter UK_TIME = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy, HH:mm")
            .withZone(ZoneId.of("Europe/London"));

    private final EmailSender emailSender;
    private final EmailProperties emailProperties;
    private final SecurityProperties securityProperties;

    public EmailListener(EmailSender emailSender, EmailProperties emailProperties,
            SecurityProperties securityProperties) {
        this.emailSender = emailSender;
        this.emailProperties = emailProperties;
        this.securityProperties = securityProperties;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSignedUp(InstitutionSignedUp event) {
        sendVerificationEmail(event.ownerEmail(), event.ownerName(), event.verificationToken());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVerificationRequested(VerificationEmailRequested event) {
        sendVerificationEmail(event.email(), event.displayName(), event.verificationToken());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStaffInvited(StaffInvited event) {
        String body = """
                Hi,

                %s has invited you to join %s on FoundHive as %s.

                Your invitation code is:

                %s

                Open the FoundHive app and choose "I have an invitation", then paste the code.
                The code works once and expires in %d days.

                If you weren't expecting this, you can ignore this email.
                """.formatted(event.inviterName(), event.institutionName(), event.role().name().toLowerCase(),
                event.invitationToken(), securityProperties.invitationLifetime().toDays());
        send(event.email(), "You're invited to join " + event.institutionName() + " on FoundHive", body);
    }

    /** Lesson 8: one summary email per person, not one email per item. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onItemsBecameOverdue(ItemsBecameOverdue event) {
        String body = """
                Hi,

                These items at %s are now past their due date:

                %s

                Open FoundHive to return, donate or dispose of them, or to keep them longer.
                """.formatted(event.institutionName(), "- " + String.join("\n- ", event.itemLines()));
        String subject = event.itemLines().size() + " item(s) now overdue at " + event.institutionName();
        for (String email : event.staffEmails()) {
            send(email, subject, body);
        }
    }

    private void sendVerificationEmail(String to, String name, String token) {
        String link = emailProperties.linkBaseUrl() + "/api/v1/auth/verify-email?token=" + token;
        String body = """
                Hi %s,

                Please confirm your email address for FoundHive by opening this link:

                %s

                The link works once and expires in %d hours.

                If you didn't sign up for FoundHive, you can ignore this email.
                """.formatted(name, link, securityProperties.emailLinkLifetime().toHours());
        send(to, "Confirm your email for FoundHive", body);
    }

    /** Lesson 11: the 6-digit login code. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onLoginCodeRequested(LoginCodeRequested event) {
        String body = """
                Hi,

                Your FoundHive code is: %s

                Type it into the app to log in. It works for %d minutes, once.

                If you didn't ask for this, someone may have typed your email by mistake. You can
                ignore this email; nobody can log in without the code.
                """.formatted(event.code(), event.minutesValid());
        send(event.email(), "Your FoundHive code: " + event.code(), body);
    }

    /** Lesson 11: something like what you lost was handed in. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPossibleMatch(PossibleMatchFound event) {
        String body = """
                Hi,

                Something that might be yours was handed in at %s:

                %s (found %s)

                Have a look, and if it's yours, claim it in the app:
                %s

                You're getting this because you reported something lost there. Close your report in
                the app to stop these emails.
                """.formatted(event.institutionName(), event.itemName(), event.dateFound(), event.boxLink());
        send(event.email(), "Was this yours? Found at " + event.institutionName(), body);
    }

    /** Lesson 12: yes or no. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onClaimDecided(ClaimDecided event) {
        if (event.approved()) {
            String body = """
                    Good news!

                    Your claim for "%s" at %s was approved.

                    Collect it by %s (UK time). Bring photo ID with the name you gave.
                    At the desk, open your claim in the app and show the pickup code.
                    """.formatted(event.itemName(), event.institutionName(), UK_TIME.format(event.pickupBy()));
            send(event.email(), "Your claim was approved: " + event.itemName(), body);
        } else {
            String body = """
                    Hi,

                    Your claim for "%s" at %s wasn't approved.

                    The reason staff gave: %s

                    If you think this is a mistake, please speak to the staff at the desk.
                    """.formatted(event.itemName(), event.institutionName(), event.reason());
            send(event.email(), "About your claim: " + event.itemName(), body);
        }
    }

    /** Lesson 12: they didn't collect it in time. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onClaimExpired(ClaimExpired event) {
        String body = """
                Hi,

                "%s" at %s wasn't collected in time, so it went back in the lost property box.

                If it's still yours, you can claim it again from the desk.
                """.formatted(event.itemName(), event.institutionName());
        send(event.email(), "Your pickup time ran out: " + event.itemName(), body);
    }

    private void send(String to, String subject, String body) {
        try {
            emailSender.send(to, subject, body);
        } catch (RuntimeException e) {
            // Never log the body: it contains a working code.
            log.warn("Could not send \"{}\" to {}: {}", subject, to, e.getMessage());
        }
    }
}
