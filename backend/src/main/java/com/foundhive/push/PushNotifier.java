package com.foundhive.push;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.foundhive.model.AppUser;
import com.foundhive.model.PushToken;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.PushTokenRepository;
import com.foundhive.repository.UserRepository;
import org.springframework.stereotype.Component;

/**
 * Lesson 18: finds the phones that belong to someone and sends them a notification.
 *
 * <p>No {@code @Transactional} on purpose, like the photo upload (lesson 9): reading the tokens is
 * quick, but sending goes over the internet, and we don't keep a database connection waiting for it.
 */
@Component
public class PushNotifier {

    private final PushTokenRepository pushTokens;
    private final ClaimantRepository claimants;
    private final UserRepository users;
    private final PushSender sender;

    public PushNotifier(PushTokenRepository pushTokens, ClaimantRepository claimants, UserRepository users,
            PushSender sender) {
        this.pushTokens = pushTokens;
        this.claimants = claimants;
        this.users = users;
        this.sender = sender;
    }

    /** Every phone of the claimant with this email address. */
    public void toClaimant(String email, String title, String body, Map<String, String> data) {
        claimants.findByEmail(email).ifPresent(claimant ->
                send(pushTokens.findByClaimantId(claimant.getId()), title, body, data));
    }

    /** Every phone of every active member of staff at this institution. */
    public void toStaff(UUID institutionId, String title, String body, Map<String, String> data) {
        List<UUID> staff = users.findByInstitutionIdOrderByDisplayNameAsc(institutionId).stream()
                .filter(AppUser::isActive)
                .map(AppUser::getId)
                .toList();
        if (!staff.isEmpty()) {
            send(pushTokens.findByUserIdIn(staff), title, body, data);
        }
    }

    private void send(List<PushToken> tokens, String title, String body, Map<String, String> data) {
        if (tokens.isEmpty()) {
            return;
        }
        List<PushMessage> messages = tokens.stream()
                .map(token -> new PushMessage(token.getToken(), title, body, data))
                .toList();
        List<String> dead = sender.send(messages);
        if (!dead.isEmpty()) {
            pushTokens.deleteByTokenIn(dead);
        }
    }
}
