package com.foundhive.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/**
 * Plain unit tests: no Spring, no database. They run in milliseconds.
 */
class ItemTest {

    private static final LocalDate FOUND = LocalDate.of(2026, 12, 1);

    private Document passport() {
        return new Document("Passport", "Red UK passport", FOUND, "Passport", "J. Okoro");
    }

    @Test
    void newItemIsHeld() {
        assertThat(passport().getStatus()).isEqualTo(ItemStatus.HELD);
    }

    @Test
    void documentIsDueSevenDaysAfterItWasFound() {
        assertThat(passport().getDueDate()).isEqualTo(LocalDate.of(2026, 12, 8));
    }

    @Test
    void notOverdueOnItsDueDate() {
        assertThat(passport().isOverdue(LocalDate.of(2026, 12, 8))).isFalse();
    }

    @Test
    void overdueTheDayAfterItsDueDate() {
        assertThat(passport().isOverdue(LocalDate.of(2026, 12, 9))).isTrue();
    }

    @Test
    void claimedItemIsNeverOverdue() {
        Document item = passport();
        item.markClaimed();
        assertThat(item.isOverdue(LocalDate.of(2027, 6, 1))).isFalse();
    }

    @Test
    void cannotClaimTwice() {
        Document item = passport();
        item.markClaimed();
        assertThatThrownBy(item::markClaimed).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void locationCanOnlyBeSetOnce() {
        Document item = passport();
        item.setLocation("Library", "Ground floor");
        assertThatThrownBy(() -> item.setLocation("Gym", "Changing room"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void blankNameIsRejected() {
        assertThatThrownBy(() -> new Other(" ", null, FOUND, "Umbrella stand"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void keysNeedAtLeastOneKey() {
        assertThatThrownBy(() -> new Keys("Keys", null, FOUND, 0, true))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void eachCategoryHasItsOwnHoldingPeriod() {
        assertThat(new Electronics("Phone", null, FOUND, "Apple", "X1").getHoldingDays()).isEqualTo(90);
        assertThat(new Bag("Backpack", null, FOUND, "Nike", "Black", "Books").getHoldingDays()).isEqualTo(60);
        assertThat(new Clothing("Coat", null, FOUND, "M", "Green").getHoldingDays()).isEqualTo(30);
    }
}
