package com.foundhive.listener;

import com.foundhive.config.EmailProperties;
import com.foundhive.config.SecurityProperties;
import com.foundhive.email.EmailSender;
import com.foundhive.event.InstitutionSignedUp;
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

    private void send(String to, String subject, String body) {
        try {
            emailSender.send(to, subject, body);
        } catch (RuntimeException e) {
            // Never log the body: it contains a working code.
            log.warn("Could not send \"{}\" to {}: {}", subject, to, e.getMessage());
        }
    }
}
