package com.foundhive.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import com.foundhive.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Tests against a real PostgreSQL in Docker, with the real Flyway migrations.
 * Each test runs in a transaction that is rolled back afterwards, so tests never see each other's data.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class ItemRepositoryTest {

    @Autowired
    private ItemRepository items;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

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
