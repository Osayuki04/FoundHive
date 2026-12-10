package com.foundhive.job;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.foundhive.config.ClaimProperties;
import com.foundhive.model.Claim;
import com.foundhive.model.ClaimStatus;
import com.foundhive.repository.ClaimRepository;
import com.foundhive.tenant.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Lesson 12: every night, two chores.
 *
 * <ol>
 *   <li>Approved claims nobody collected within the pickup time expire, and the item goes back in the
 *       box for someone else.</li>
 *   <li>Claims that ended more than 90 days ago lose their personal answers (name, phone,
 *       description). We keep the outcome ("approved", "collected") for the record.</li>
 * </ol>
 *
 * <p>The same shape as {@link OverdueItemsJob}: find work in every institution, then handle one
 * institution at a time with its badge on.
 */
@Component
public class ClaimsJob {

    private static final Logger log = LoggerFactory.getLogger(ClaimsJob.class);

    private final ClaimRepository claims;
    private final ClaimsBatch batch;
    private final ClaimProperties properties;
    private final Clock clock;

    public ClaimsJob(ClaimRepository claims, ClaimsBatch batch, ClaimProperties properties, Clock clock) {
        this.claims = claims;
        this.batch = batch;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Lesson 20: the timetable calls this, and only one copy of the app gets the lock
     * ({@link com.foundhive.config.SchedulerLockConfig}). Tests call {@link #run()} directly.
     */
    @Scheduled(cron = "${foundhive.jobs.claims-cron}", zone = "${foundhive.jobs.zone}")
    @SchedulerLock(name = "claims")
    public void nightly() {
        run();
    }

    public void run() {
        Instant now = Instant.now(clock);
        Map<UUID, List<UUID>> expiredByInstitution = new LinkedHashMap<>();
        for (Claim claim : claims.findByStatusAndPickupByBefore(ClaimStatus.APPROVED, now)) {
            expiredByInstitution.computeIfAbsent(claim.getInstitutionId(), key -> new java.util.ArrayList<>())
                    .add(claim.getId());
        }
        for (Map.Entry<UUID, List<UUID>> entry : expiredByInstitution.entrySet()) {
            TenantContext.set(entry.getKey());
            try {
                batch.expire(entry.getKey(), entry.getValue());
            } catch (RuntimeException e) {
                log.error("Expiring claims failed for institution {}", entry.getKey(), e);
            } finally {
                TenantContext.clear();
            }
        }
        int forgotten = batch.forgetOldAnswers(now.minus(properties.forgetAfter()));
        if (forgotten > 0) {
            log.info("Claims job: removed personal details from {} old claim(s)", forgotten);
        }
    }
}
