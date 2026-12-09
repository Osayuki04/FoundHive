package com.foundhive.job;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.foundhive.repository.ItemRepository;
import com.foundhive.tenant.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Lesson 8: every night, items kept past their due date become OVERDUE, and each institution's
 * staff get one email listing them.
 *
 * <p>Think of a caretaker who walks round every box at 2 am with a list. Nobody asked them to;
 * the clock did.
 *
 * <p>This runs with nobody logged in, so there is no institution "badge" ({@link TenantContext}).
 * It finds the items in every institution with plain SQL, then handles one institution at a time,
 * pinning that institution's badge on first, so the normal {@code @TenantId} rules apply again.
 */
@Component
public class OverdueItemsJob {

    private static final Logger log = LoggerFactory.getLogger(OverdueItemsJob.class);

    private final ItemRepository items;
    private final OverdueBatch batch;
    private final Clock clock;

    public OverdueItemsJob(ItemRepository items, OverdueBatch batch, Clock clock) {
        this.items = items;
        this.batch = batch;
        this.clock = clock;
    }

    /**
     * "0 0 2 * * *" means: second 0, minute 0, hour 2, every day, every month, any weekday.
     * The time zone matters: 2 am in London, not 2 am somewhere else.
     *
     * <p>Lesson 20: {@code @SchedulerLock} means only one copy of the app runs it
     * ({@link com.foundhive.config.SchedulerLockConfig}).
     */
    @Scheduled(cron = "${foundhive.jobs.overdue-cron}", zone = "${foundhive.jobs.zone}")
    @SchedulerLock(name = "overdue-items")
    public void nightly() {
        run();
    }

    /**
     * The job itself. Tests call this directly; the timetable calls {@link #nightly()}.
     *
     * @return how many items became overdue (tests use this)
     */
    public int run() {
        LocalDate today = LocalDate.now(clock);
        Map<UUID, List<UUID>> byInstitution = new LinkedHashMap<>();
        for (Object[] row : items.findHeldPastDueInAllInstitutions(today)) {
            byInstitution.computeIfAbsent((UUID) row[1], key -> new java.util.ArrayList<>()).add((UUID) row[0]);
        }
        int total = 0;
        for (Map.Entry<UUID, List<UUID>> entry : byInstitution.entrySet()) {
            TenantContext.set(entry.getKey());
            try {
                total += batch.markOverdue(entry.getKey(), entry.getValue(), today);
            } catch (RuntimeException e) {
                // One institution failing must not stop the others. Tomorrow's run tries again.
                log.error("Overdue job failed for institution {}", entry.getKey(), e);
            } finally {
                TenantContext.clear();
            }
        }
        if (total > 0) {
            log.info("Overdue job: {} item(s) in {} institution(s) became overdue", total, byInstitution.size());
        }
        return total;
    }
}
