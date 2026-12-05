package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import com.foundhive.config.SecurityProperties;
import com.foundhive.dto.AcceptInvitationRequest;
import com.foundhive.dto.InvitationResponse;
import com.foundhive.dto.MessageResponse;
import com.foundhive.event.InvitationAccepted;
import com.foundhive.event.StaffInvited;
import com.foundhive.exception.BadRequestException;
import com.foundhive.exception.ConflictException;
import com.foundhive.model.AppUser;
import com.foundhive.model.Institution;
import com.foundhive.model.Invitation;
import com.foundhive.model.Role;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.InvitationRepository;
import com.foundhive.repository.UserRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.security.SecureTokens;
import com.foundhive.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owners invite people by email. The person gets a one-time code and uses it to make their account.
 */
@Service
public class InvitationService {

    private final InvitationRepository invitations;
    private final UserRepository users;
    private final InstitutionRepository institutions;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;
    private final SecurityProperties properties;
    private final Clock clock;

    public InvitationService(InvitationRepository invitations, UserRepository users,
            InstitutionRepository institutions, PasswordEncoder passwordEncoder, CurrentUser currentUser,
            ApplicationEventPublisher events, SecurityProperties properties, Clock clock) {
        this.invitations = invitations;
        this.users = users;
        this.institutions = institutions;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
        this.events = events;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Invites someone to the current institution. Inviting the same email again cancels the old
     * invitation and sends a fresh code.
     */
    @Transactional
    public InvitationResponse invite(String rawEmail, Role role) {
        String email = EmailAddresses.normalise(rawEmail);
        if (users.existsByEmail(email)) {
            throw new ConflictException("This email already has a FoundHive account.");
        }
        Instant now = Instant.now(clock);
        invitations.findByInstitutionIdAndEmail(TenantContext.get(), email)
                .forEach(old -> old.revoke(now));

        String token = SecureTokens.newToken();
        Invitation invitation = invitations.save(new Invitation(TenantContext.get(), email, role,
                SecureTokens.hash(token), currentUser.id(), now.plus(properties.invitationLifetime())));

        Institution institution = institutions.findById(TenantContext.get()).orElseThrow();
        AppUser inviter = users.findById(currentUser.id()).orElseThrow();
        events.publishEvent(new StaffInvited(institution.getId(), institution.getName(), inviter.getId(),
                inviter.getDisplayName(), invitation.getId(), email, role, token));
        return InvitationResponse.from(invitation, now);
    }

    @Transactional(readOnly = true)
    public List<InvitationResponse> list() {
        Instant now = Instant.now(clock);
        return invitations.findByInstitutionIdOrderByCreatedAtDesc(TenantContext.get()).stream()
                .map(invitation -> InvitationResponse.from(invitation, now)).toList();
    }

    /**
     * The invited person makes their account. Their email counts as confirmed: the code reached
     * their inbox, which is exactly what a confirmation link proves.
     */
    @Transactional
    public MessageResponse accept(AcceptInvitationRequest request) {
        Instant now = Instant.now(clock);
        Invitation invitation = invitations.findByTokenHash(SecureTokens.hash(request.token()))
                .filter(i -> i.isPending(now))
                .orElseThrow(() -> new BadRequestException(
                        "This invitation doesn't work any more. It may have been used, cancelled or expired. "
                                + "Ask for a new one."));
        if (users.existsByEmail(invitation.getEmail())) {
            throw new ConflictException("This email already has a FoundHive account.");
        }
        try {
            AppUser user = users.save(new AppUser(invitation.getInstitutionId(), invitation.getEmail(),
                    request.yourName().strip(), passwordEncoder.encode(request.password()), invitation.getRole()));
            user.markEmailVerified(now);
            invitation.accept(now);
            users.flush();
            events.publishEvent(new InvitationAccepted(invitation.getInstitutionId(), user.getId(), user.getEmail(),
                    user.getRole()));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This email already has a FoundHive account.");
        }
        return new MessageResponse("Welcome to FoundHive! You can log in now.");
    }
}
