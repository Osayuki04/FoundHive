package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;

import com.foundhive.config.SecurityProperties;
import com.foundhive.dto.MessageResponse;
import com.foundhive.event.EmailVerified;
import com.foundhive.event.VerificationEmailRequested;
import com.foundhive.exception.BadRequestException;
import com.foundhive.model.AppUser;
import com.foundhive.model.EmailVerification;
import com.foundhive.repository.EmailVerificationRepository;
import com.foundhive.repository.UserRepository;
import com.foundhive.security.SecureTokens;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * "Prove this email address is yours": make a one-time link, and check it when it comes back.
 */
@Service
public class EmailVerificationService {

    static final String RESEND_MESSAGE =
            "If that address has an account that isn't confirmed yet, we've sent a new link.";

    private final EmailVerificationRepository verifications;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final SecurityProperties properties;
    private final Clock clock;

    public EmailVerificationService(EmailVerificationRepository verifications, UserRepository users,
            ApplicationEventPublisher events, SecurityProperties properties, Clock clock) {
        this.verifications = verifications;
        this.users = users;
        this.events = events;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Makes a new link code for this user and saves its hash.
     *
     * @return the code itself, to put in the email. This is the only moment it exists in plain text.
     */
    @Transactional
    public String createLinkFor(AppUser user) {
        String token = SecureTokens.newToken();
        Instant expiresAt = Instant.now(clock).plus(properties.emailLinkLifetime());
        verifications.save(new EmailVerification(user.getId(), SecureTokens.hash(token), expiresAt));
        return token;
    }

    /**
     * Someone opened the link. If the code is real, unused and in date, their email is confirmed.
     */
    @Transactional
    public MessageResponse verify(String token) {
        Instant now = Instant.now(clock);
        EmailVerification verification = verifications.findByTokenHash(SecureTokens.hash(token))
                .filter(v -> v.isUsable(now))
                .orElseThrow(() -> new BadRequestException(
                        "This link doesn't work any more. It may have been used already or expired. "
                                + "Ask for a new one."));
        verification.markUsed(now);
        AppUser user = users.findById(verification.getUserId()).orElseThrow();
        user.markEmailVerified(now);
        events.publishEvent(new EmailVerified(user.getInstitutionId(), user.getId()));
        return new MessageResponse("Your email is confirmed. You can log in now.");
    }

    /**
     * "Send me a new link." The answer is the same whether or not the address has an account, so
     * nobody can use this to find out who has signed up.
     */
    @Transactional
    public MessageResponse resend(String email) {
        users.findByEmail(EmailAddresses.normalise(email))
                .filter(user -> !user.isEmailVerified() && user.isActive())
                .ifPresent(user -> events.publishEvent(new VerificationEmailRequested(
                        user.getId(), user.getEmail(), user.getDisplayName(), createLinkFor(user))));
        return new MessageResponse(RESEND_MESSAGE);
    }
}
