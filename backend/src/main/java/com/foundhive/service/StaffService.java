package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.foundhive.dto.StaffResponse;
import com.foundhive.event.StaffRemoved;
import com.foundhive.event.StaffRoleChanged;
import com.foundhive.exception.ConflictException;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.AppUser;
import com.foundhive.model.Role;
import com.foundhive.repository.RefreshTokenRepository;
import com.foundhive.repository.UserRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The people who work at the current institution.
 *
 * <p>Users aren't filtered by Hibernate automatically, so <b>every</b> query here passes
 * {@code TenantContext.get()} by hand. {@code StaffApiTest} checks that one institution can't see
 * or change another's staff.
 */
@Service
public class StaffService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public StaffService(UserRepository users, RefreshTokenRepository refreshTokens, CurrentUser currentUser,
            ApplicationEventPublisher events, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.currentUser = currentUser;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> list() {
        return users.findByInstitutionIdOrderByDisplayNameAsc(TenantContext.get()).stream()
                .map(StaffResponse::from).toList();
    }

    /**
     * Makes someone an owner, or turns an owner back into staff. Their new role is in their next
     * access token, so within 15 minutes at most.
     */
    @Transactional
    public StaffResponse changeRole(UUID userId, Role newRole) {
        AppUser user = findOrThrow(userId);
        Role oldRole = user.getRole();
        if (oldRole == newRole) {
            return StaffResponse.from(user);
        }
        if (oldRole == Role.OWNER) {
            keepAtLeastOneOwner(user);
        }
        user.changeRole(newRole);
        events.publishEvent(new StaffRoleChanged(TenantContext.get(), currentUser.id(), user.getId(),
                user.getEmail(), oldRole, newRole));
        users.flush();
        return StaffResponse.from(user);
    }

    /**
     * Removes someone from the staff. Their account is switched off, not deleted, and all their
     * refresh tokens stop working at once. An access token they already have keeps working until it
     * runs out (15 minutes at most).
     */
    @Transactional
    public void remove(UUID userId) {
        AppUser user = findOrThrow(userId);
        if (!user.isActive()) {
            return;
        }
        if (user.getRole() == Role.OWNER) {
            keepAtLeastOneOwner(user);
        }
        Instant now = Instant.now(clock);
        user.disable(now);
        refreshTokens.revokeAllForUser(user.getId(), now);
        events.publishEvent(new StaffRemoved(TenantContext.get(), currentUser.id(), user.getId(), user.getEmail()));
    }

    /**
     * An institution with no owner can never invite anyone again. So the last owner can't be removed
     * or turned into staff: make someone else an owner first.
     */
    private void keepAtLeastOneOwner(AppUser owner) {
        long activeOwners = users.countByInstitutionIdAndRoleAndDisabledAtIsNull(TenantContext.get(), Role.OWNER);
        if (owner.isActive() && activeOwners <= 1) {
            throw new ConflictException("An institution needs at least one owner. Make someone else an owner first.");
        }
    }

    /** Only finds people in the current institution. Anyone else is "not found" (404, not 403). */
    private AppUser findOrThrow(UUID userId) {
        return users.findByIdAndInstitutionId(userId, TenantContext.get())
                .orElseThrow(() -> new NotFoundException("Staff member not found"));
    }
}
