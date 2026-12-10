package com.foundhive.listener;

import com.foundhive.event.ClaimChanged;
import com.foundhive.event.ItemAdded;
import com.foundhive.event.ItemStatusChanged;
import com.foundhive.event.LoggedIn;
import com.foundhive.event.PossibleMatchFound;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Lesson 19: business numbers. Spring already counts requests and their speed; these count what the
 * product is for: items handed in, claims, matches. A third listener on the same events (after the
 * emails in lesson 7 and the notifications in lesson 18), and still no service changed.
 *
 * <p>A <b>counter</b> only goes up. Prometheus reads it every 15 seconds and works out "how many per
 * hour" itself. Tags split one counter into groups, like a GROUP BY: {@code step=CLAIM_APPROVED}.
 *
 * <p>No institution tag on purpose: one line per institution would mean thousands of lines in
 * Prometheus ("high cardinality"), which makes it slow and expensive. Per-institution numbers belong
 * in SQL reports.
 */
@Component
public class MetricsListener {

    private final MeterRegistry metrics;

    public MetricsListener(MeterRegistry metrics) {
        this.metrics = metrics;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onItemAdded(ItemAdded event) {
        metrics.counter("foundhive.items.added").increment();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onItemStatusChanged(ItemStatusChanged event) {
        metrics.counter("foundhive.items.status.changed", "to", event.to().name()).increment();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onClaimChanged(ClaimChanged event) {
        metrics.counter("foundhive.claims", "step", event.action().name()).increment();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPossibleMatch(PossibleMatchFound event) {
        metrics.counter("foundhive.matches.found").increment();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onStaffLogin(LoggedIn event) {
        metrics.counter("foundhive.staff.logins").increment();
    }
}
