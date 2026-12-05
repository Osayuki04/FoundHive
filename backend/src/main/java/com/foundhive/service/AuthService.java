package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.foundhive.config.SecurityProperties;
import com.foundhive.dto.InstitutionResponse;
import com.foundhive.dto.MeResponse;
import com.foundhive.dto.TokenResponse;
import com.foundhive.event.LoggedIn;
import com.foundhive.exception.ForbiddenException;
import com.foundhive.exception.UnauthorizedException;
import com.foundhive.model.AppUser;
import com.foundhive.model.RefreshToken;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.RefreshTokenRepository;
import com.foundhive.repository.UserRepository;
import com.foundhive.security.AccessTokenIssuer;
import com.foundhive.security.SecureTokens;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logging in, staying logged in (refresh), and logging out.
 */
@Service
public class AuthService {

    static final String WRONG_LOGIN = "Email or password is wrong.";

    private final UserRepository users;
    private final InstitutionRepository institutions;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokens;
    private final ApplicationEventPublisher events;
    private final SecurityProperties properties;
    private final Clock clock;
    /** A real hash of a random password, used to keep "no such email" as slow as "wrong password". */
    private final String dummyHash;

    public AuthService(UserRepository users, InstitutionRepository institutions, RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder, AccessTokenIssuer accessTokens, ApplicationEventPublisher events,
            SecurityProperties properties, Clock clock) {
        this.users = users;
        this.institutions = institutions;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.accessTokens = accessTokens;
        this.events = events;
        this.properties = properties;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode(SecureTokens.newToken());
    }

    /**
     * Checks the email and password, and hands out a new pair of tokens.
     *
     * <p>"No such email" and "wrong password" get exactly the same answer, so nobody can use the
     * login form to find out who has an account.
     */
    @Transactional
    public TokenResponse login(String email, String password) {
        AppUser user = users.findByEmail(EmailAddresses.normalise(email)).orElse(null);
        if (user == null) {
            // Still run BCrypt once, so this answer takes as long as a wrong password does.
            passwordEncoder.matches(password, dummyHash);
            throw new UnauthorizedException(WRONG_LOGIN);
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash()) || !user.isActive()) {
            throw new UnauthorizedException(WRONG_LOGIN);
        }
        if (!user.isEmailVerified()) {
            // Safe to say: only someone who knows the password gets this far.
            throw new ForbiddenException("Confirm your email first. Open the link we sent, or ask for a new one.");
        }
        events.publishEvent(new LoggedIn(user.getInstitutionId(), user.getId()));
        return issueTokens(user, UUID.randomUUID());
    }

    /**
     * Swaps a refresh token for a new pair. Each refresh token works <b>once</b>.
     *
     * <p>If a refresh token that was already used comes back, someone has a copy of it: maybe a
     * thief, maybe the real user. We can't tell which, so we end the whole login (every token in the
     * family). The real user just logs in again; the thief is locked out.
     *
     * <p>{@code noRollbackFor}: normally an exception undoes the transaction. Here we want the
     * "end the whole login" change to be saved even though we answer 401.
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public TokenResponse refresh(String rawRefreshToken) {
        Instant now = Instant.now(clock);
        RefreshToken token = refreshTokens.findByTokenHash(SecureTokens.hash(rawRefreshToken))
                .orElseThrow(() -> new UnauthorizedException("That refresh token isn't valid. Log in again."));
        if (token.isUsed()) {
            refreshTokens.revokeFamily(token.getFamilyId(), now);
            throw new UnauthorizedException("That refresh token was already used, so we ended this login to be safe. "
                    + "Log in again.");
        }
        if (token.isRevoked() || token.isExpired(now)) {
            throw new UnauthorizedException("That refresh token has expired or was ended. Log in again.");
        }
        AppUser user = users.findById(token.getUserId())
                .filter(AppUser::isActive)
                .orElseThrow(() -> new UnauthorizedException("That refresh token isn't valid. Log in again."));
        token.markUsed(now);
        // Flush now: if another request used this same token a moment ago, @Version notices here (409).
        refreshTokens.flush();
        // The new access token is made from the user as they are NOW, so a role change shows up here.
        return issueTokens(user, token.getFamilyId());
    }

    /** Ends this login: the refresh token, and every token that came from it, stop working. */
    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokens.findByTokenHash(SecureTokens.hash(rawRefreshToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId(), Instant.now(clock)));
    }

    @Transactional(readOnly = true)
    public MeResponse me(UUID userId) {
        AppUser user = users.findById(userId).filter(AppUser::isActive)
                .orElseThrow(() -> new UnauthorizedException("Log in again."));
        InstitutionResponse institution = institutions.findById(user.getInstitutionId())
                .map(InstitutionResponse::from).orElseThrow();
        return new MeResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(), institution);
    }

    private TokenResponse issueTokens(AppUser user, UUID familyId) {
        String refreshToken = SecureTokens.newToken();
        Instant expiresAt = Instant.now(clock).plus(properties.refreshTokenLifetime());
        refreshTokens.save(new RefreshToken(user.getId(), familyId, SecureTokens.hash(refreshToken), expiresAt));
        return new TokenResponse(accessTokens.issueFor(user), "Bearer", accessTokens.lifetimeSeconds(), refreshToken);
    }
}
