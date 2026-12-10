package com.foundhive.job;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import com.foundhive.TestcontainersConfiguration;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.core.SimpleLock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Lesson 20: the nightly jobs book the "meeting room" before they start, and skip it if it's taken.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SchedulerLockTest {

    @Autowired
    private ClaimsJob claimsJob;

    @Autowired
    private OverdueItemsJob overdueJob;

    @Autowired
    private LockProvider lockProvider;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void theNightlyJobWritesItsNameInTheLockTable() {
        claimsJob.nightly();
        Integer rows = jdbc.queryForObject("select count(*) from shedlock where name = 'claims'", Integer.class);
        assertThat(rows).isEqualTo(1);
    }

    @Test
    void whileAnotherCopyHoldsTheLockTheJobStaysAway() {
        // Pretend another copy of the app (another server) is running the job right now.
        Optional<SimpleLock> otherCopy = lockProvider.lock(
                new LockConfiguration(Instant.now(), "overdue-items", Duration.ofMinutes(5), Duration.ZERO));
        assertThat(otherCopy).isPresent();
        String before = jdbc.queryForObject("select locked_by || lock_until from shedlock where name = 'overdue-items'",
                String.class);

        overdueJob.nightly();   // our copy: sees the sign on the door, and leaves

        String after = jdbc.queryForObject("select locked_by || lock_until from shedlock where name = 'overdue-items'",
                String.class);
        assertThat(after).isEqualTo(before);
        otherCopy.get().unlock();
    }
}
