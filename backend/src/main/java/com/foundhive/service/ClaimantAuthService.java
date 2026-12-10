package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.foundhive.config.SecurityProperties;
import com.foundhive.dto.MessageResponse;
import com.foundhive.dto.TokenResponse;
import com.foundhive.event.LoginCodeRequested;
import com.foundhive.exception.UnauthorizedException;
import com.foundhive.model.Claimant;
import com.foundhive.model.LoginCode;
import com.foundhive.ratelimit.RateLimiter;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.LoginCodeRepository;
import com.foundhive.security.SecureTokens;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 11: members of the public log in without a password.
 *
 * <ol>
 *   <li>They type their email. We email them a 6-digit code.</li>
 *   <li>They type the code. If it's right, they're in, and their account is made the first time.</li>
 * </ol>
 *
 * <p>Someone who lost their umbrella won't create a password for it, and a password they'd forget
 * is worse than none. Owning the inbox is the proof. (This is also how many shops and apps work.)
 */
@Service
public class ClaimantAuthService {

    private static final String WRONG_CODE = "That code is wrong or has expired. Ask for a new one.";

    private final LoginCodeRepository loginCodes;
    private final ClaimantRepository claimants;
    private final AuthService authService;
    private final SecurityProperties properties;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final RateLimiter rateLimiter;

    public ClaimantAuthService(LoginCodeRepository loginCodes, ClaimantRepository claimants,
            AuthService authService, SecurityProperties properties, ApplicationEventPublisher events, Clock clock,
            RateLimiter rateLimiter) {
        this.loginCodes = loginCodes;
        this.claimants = claimants;
        this.authService = authService;
        this.properties = properties;
        this.events = events;
        this.clock = clock;
        this.rateLimiter = rateLimiter;
    }

    /**
     * Always answers the same way, for any email: we don't say whether someone has an account.
     */
    @Transactional
    public MessageResponse sendCode(String rawEmail) {
        String email = EmailAddresses.normalise(rawEmail);
        String answer = "We've emailed you a 6-digit code. It works for "
                + properties.loginCodeLifetime().toMinutes() + " minutes.";
        // Lesson 13: at most 3 codes per email per 15 minutes, so nobody can flood someone's inbox.
        // Over the limit we answer exactly the same, but send nothing: no clue for an attacker.
        if (!rateLimiter.tryTake("code-email", email)) {
            return new MessageResponse(answer);
        }
        String code = SecureTokens.newSixDigitCode();
        loginCodes.deleteUnusedFor(email);
        loginCodes.save(new LoginCode(email, hashOf(email, code),
                Instant.now(clock).plus(properties.loginCodeLifetime())));
        events.publishEvent(new LoginCodeRequested(email, code, properties.loginCodeLifetime().toMinutes()));
        return new MessageResponse(answer);
    }

    /**
     * {@code noRollbackFor}: a wrong guess must be <b>counted</b> even though we answer 401. Without
     * it, the 401 would undo the count, and someone could guess forever.
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public TokenResponse logIn(String rawEmail, String code) {
        String email = EmailAddresses.normalise(rawEmail);
        Instant now = Instant.now(clock);
        LoginCode loginCode = loginCodes.findFirstByEmailOrderByCreatedAtDesc(email)
                .filter(candidate -> candidate.isUsable(now))
                .orElseThrow(() -> new UnauthorizedException(WRONG_CODE));
        if (!SecureTokens.sameHash(loginCode.getCodeHash(), hashOf(email, code))) {
            loginCode.countWrongGuess();
            throw new UnauthorizedException(WRONG_CODE);
        }
        loginCode.markUsed(now);
        Claimant claimant = claimants.findByEmail(email).orElseGet(() -> claimants.save(new Claimant(email)));
        claimant.loggedIn(now);
        return authService.issueClaimantTokens(claimant, UUID.randomUUID());
    }

    /** The email is mixed in, so a code is only right for the address it was sent to. */
    private String hashOf(String email, String code) {
        return SecureTokens.keyedHash(properties.jwtSecret(), email + ":" + code);
    }
}
