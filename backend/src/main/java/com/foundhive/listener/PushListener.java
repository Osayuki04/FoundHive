package com.foundhive.listener;

import java.util.Map;

import com.foundhive.event.ClaimChanged;
import com.foundhive.event.ClaimDecided;
import com.foundhive.event.ClaimExpired;
import com.foundhive.event.PossibleMatchFound;
import com.foundhive.model.AuditAction;
import com.foundhive.push.PushNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Lesson 18: a second reaction to the same events the emails use (lesson 7's idea paying off:
 * adding push notifications didn't change a single service).
 *
 * <p>AFTER_COMMIT, like emails: never tell someone about something that was rolled back.
 * {@code fallbackExecution}: the nightly claims job publishes {@link ClaimExpired} too, and it may
 * not be inside a transaction when it does.
 *
 * <p>The {@code data} tells the app which screen to open when the notification is tapped.
 */
@Component
public class PushListener {

    private static final Logger log = LoggerFactory.getLogger(PushListener.class);

    private final PushNotifier notifier;

    public PushListener(PushNotifier notifier) {
        this.notifier = notifier;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPossibleMatch(PossibleMatchFound event) {
        safely(() -> notifier.toClaimant(event.email(), "Was this yours?",
                event.itemName() + " was handed in at " + event.institutionName() + ".",
                Map.of("screen", "box", "boxLink", event.boxLink())));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onClaimDecided(ClaimDecided event) {
        String title = event.approved() ? "Your claim was approved" : "Your claim was turned down";
        String body = event.approved()
                ? "Collect your " + event.itemName() + " from " + event.institutionName() + "."
                : "Open the app to read why.";
        safely(() -> notifier.toClaimant(event.email(), title, body, Map.of("screen", "me")));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onClaimExpired(ClaimExpired event) {
        safely(() -> notifier.toClaimant(event.email(), "Your pickup time ran out",
                event.itemName() + " went back in the box at " + event.institutionName() + ".",
                Map.of("screen", "me")));
    }

    /** Staff hear about new claims, so nobody waits days for an answer. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onClaimChanged(ClaimChanged event) {
        if (event.action() != AuditAction.CLAIM_SUBMITTED) {
            return;
        }
        safely(() -> notifier.toStaff(event.institutionId(), "New claim", event.details(),
                Map.of("screen", "staff-claim", "claimId", event.claimId().toString())));
    }

    private static void safely(Runnable send) {
        try {
            send.run();
        } catch (RuntimeException e) {
            log.warn("Push notification failed: {}", e.getMessage());
        }
    }
}
