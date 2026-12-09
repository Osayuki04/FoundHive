package com.foundhive.service;

import com.foundhive.config.PublicBoxProperties;
import com.foundhive.dto.InstitutionResponse;
import com.foundhive.dto.SignupRequest;
import com.foundhive.dto.SignupResponse;
import com.foundhive.event.InstitutionSignedUp;
import com.foundhive.exception.ConflictException;
import com.foundhive.model.AppUser;
import com.foundhive.model.Institution;
import com.foundhive.model.Role;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Signs a new institution up: the institution, its owner's account, and a "confirm your email" link.
 */
@Service
public class SignupService {

    private final InstitutionRepository institutions;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerification;
    private final ApplicationEventPublisher events;
    private final PublicBoxProperties publicBox;

    public SignupService(InstitutionRepository institutions, UserRepository users, PasswordEncoder passwordEncoder,
            EmailVerificationService emailVerification, ApplicationEventPublisher events,
            PublicBoxProperties publicBox) {
        this.institutions = institutions;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.emailVerification = emailVerification;
        this.events = events;
        this.publicBox = publicBox;
    }

    /**
     * {@code @Transactional} makes the whole method one unit: all of it is saved, or none of it.
     * If the owner can't be saved, the institution is not saved either. An institution with no owner
     * would be stuck forever: nobody could log in to it, and its short name would be taken.
     *
     * @throws ConflictException if the short name or the email is already taken
     */
    @Transactional
    public SignupResponse signUp(SignupRequest request) {
        String email = EmailAddresses.normalise(request.email());
        if (institutions.existsBySlug(request.slug())) {
            throw new ConflictException("The short name '" + request.slug() + "' is already taken");
        }
        if (users.existsByEmail(email)) {
            throw new ConflictException("There's already an account with this email. Try logging in.");
        }
        try {
            Institution institution = institutions.save(
                    new Institution(request.institutionName().strip(), request.slug()));
            // The password goes in, a BCrypt hash comes out. Only the hash is saved.
            AppUser owner = users.save(new AppUser(institution.getId(), email, request.yourName().strip(),
                    passwordEncoder.encode(request.password()), Role.OWNER));
            // Send everything to the database now, so a clash with a UNIQUE rule shows up here.
            users.flush();
            String token = emailVerification.createLinkFor(owner);
            // The email listener waits until all of this is saved before it sends anything.
            events.publishEvent(new InstitutionSignedUp(institution.getId(), institution.getName(), owner.getId(),
                    email, owner.getDisplayName(), token));
            return new SignupResponse(InstitutionResponse.from(institution, publicBox.linkFor(institution.getPublicCode())), email,
                    "Nearly there! We've sent a link to " + email + ". Open it to confirm your email, then log in.");
        } catch (DataIntegrityViolationException e) {
            // Two people signed up with the same short name or email at the same moment.
            throw new ConflictException("That short name or email was just taken. Try another.");
        }
    }
}
