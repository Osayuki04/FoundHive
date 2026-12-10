package com.foundhive.service;

import com.foundhive.model.PushToken;
import com.foundhive.repository.PushTokenRepository;
import com.foundhive.security.AccessTokenIssuer;
import com.foundhive.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 18: remembers which phone belongs to whom, so notifications reach the right person.
 */
@Service
public class PushTokenService {

    private final PushTokenRepository pushTokens;
    private final CurrentUser currentUser;

    public PushTokenService(PushTokenRepository pushTokens, CurrentUser currentUser) {
        this.pushTokens = pushTokens;
        this.currentUser = currentUser;
    }

    /** Works for staff and claimants. Saving the same token again is fine (it may move to a new owner). */
    @Transactional
    public void register(String token) {
        PushToken pushToken = pushTokens.findByToken(token).orElseGet(() -> new PushToken(token));
        if (AccessTokenIssuer.CLAIMANT_ROLE.equals(currentUser.role())) {
            pushToken.belongsToClaimant(currentUser.id());
        } else {
            pushToken.belongsToUser(currentUser.id());
        }
        pushTokens.save(pushToken);
    }

    /** On logging out: this phone shouldn't get my notifications any more. Only my own token can go. */
    @Transactional
    public void forget(String token) {
        pushTokens.deleteMine(token, currentUser.id());
    }
}
