package com.foundhive.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.TestcontainersConfiguration;
import com.foundhive.model.Bag;
import com.foundhive.model.Clothing;
import com.foundhive.model.Electronics;
import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import com.foundhive.model.Jewellery;
import com.foundhive.model.Keys;
import com.foundhive.model.Location;
import com.foundhive.model.Other;
import com.foundhive.tenant.TenantContext;
import com.foundhive.tenant.TenantIdentifierResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.context.transaction.BeforeTransaction;

/**
 * Tests against a real PostgreSQL in Docker, with the real Flyway migrations.
 * Each test runs in a transaction that is rolled back afterwards, so tests never see each other's data.
 *
 * <p>Since lesson 4 every item belongs to an institution, so before each test we create one and
 * pin its id on the test (the same thing {@code TenantInterceptor} does for a web request).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TenantIdentifierResolver.class})
class ItemRepositoryTest {

    @Autowired
    private ItemRepository items;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID institutionId;

    /**
     * Runs before the test's transaction starts. That matters: Hibernate asks "which institution?"
     * when the transaction starts, so the badge must already be on.
     */
    @BeforeTransaction
    void createInstitution() {
        institutionId = UUID.randomUUID();
        // Lesson 10 added public_code, which can't be empty, so this plain SQL must fill it in too.
        jdbc.update("INSERT INTO institutions (id, version, name, slug, public_code, created_at) "
                        + "VALUES (?, 0, ?, ?, ?, now())",
                institutionId, "Test box", "test-" + institutionId, institutionId.toString().substring(0, 12));
        TenantContext.set(institutionId);
    }

    @AfterTransaction
    void clearInstitution() {
        TenantContext.clear();
    }

    @Test
    void savedItemGetsTheCurrentInstitution() {
        Item saved = items.save(new Keys("Car keys", null, LocalDate.of(2026, 12, 1), 1, false));
        entityManager.flush();

        UUID storedInstitution = jdbc.queryForObject(
                "SELECT institution_id FROM items WHERE id = ?", UUID.class, saved.getId());

        assertThat(storedInstitution).isEqualTo(institutionId);
    }

    @Test
    void savedItemGetsAnId() {
        Item saved = items.save(new Keys("Car keys", "Toyota fob", LocalDate.of(2026, 12, 1), 2, true));

        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void readingBackAsItemGivesTheRightSubclass() {
        Item saved = items.save(new Electronics("Phone", "Black, cracked screen",
                LocalDate.of(2026, 12, 1), "Samsung", "R58N12345"));
        entityManager.flush();
        entityManager.clear(); // forget the object, so the next line really reads from the database

        Item loaded = items.findById(saved.getId()).orElseThrow();

        assertThat(loaded).isInstanceOf(Electronics.class);
        assertThat(((Electronics) loaded).getSerialNumber()).isEqualTo("R58N12345");
        assertThat(loaded.getHoldingDays()).isEqualTo(90);
    }

    @Test
    void categoryColumnRecordsTheSubclass() {
        Item saved = items.save(new Bag("Backpack", null, LocalDate.of(2026, 12, 1), "Nike", "Black", "Books"));
        entityManager.flush();

        String category = jdbc.queryForObject(
                "SELECT category FROM items WHERE id = ?", String.class, saved.getId());

        assertThat(category).isEqualTo("BAG");
    }

    @Test
    void locationIsStoredInTheItemsRow() {
        Item item = new Clothing("Scarf", null, LocalDate.of(2026, 12, 2), null, "Red");
        item.setLocation("Library", "2nd floor");
        Item saved = items.save(item);
        entityManager.flush();
        entityManager.clear();

        Item loaded = items.findById(saved.getId()).orElseThrow();

        assertThat(loaded.getLocation()).isEqualTo(new Location("Library", "2nd floor"));
    }

    @Test
    void findByStatusReturnsOnlyThatStatusNewestFirst() {
        Item older = items.save(new Other("Umbrella", null, LocalDate.of(2026, 11, 20), "Umbrella"));
        Item newer = items.save(new Other("Water bottle", null, LocalDate.of(2026, 12, 2), "Bottle"));
        Item claimed = new Other("Lunch box", null, LocalDate.of(2026, 12, 1), "Box");
        claimed.markClaimed();
        items.save(claimed);

        assertThat(items.findByStatusOrderByDateFoundDesc(ItemStatus.HELD))
                .extracting(Item::getId)
                .containsExactly(newer.getId(), older.getId());
        assertThat(items.countByStatus(ItemStatus.CLAIMED)).isEqualTo(1);
    }

    @Test
    void versionGoesUpOnEveryUpdate() {
        Item item = items.save(new Jewellery("Ring", "Silver band", LocalDate.of(2026, 12, 1), "Silver", 40));
        entityManager.flush();
        long before = item.getVersion();

        item.setDescription("Silver band with engraving");
        entityManager.flush();

        assertThat(item.getVersion()).isEqualTo(before + 1);
    }
}
