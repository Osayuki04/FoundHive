package com.foundhive.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Database access for items. This is an interface only: Spring Data writes the class that
 * implements it when the app starts, including the SQL for each method below.
 *
 * <p>{@link JpaRepository} already gives us save, findById, findAll, delete, count and more.
 */
public interface ItemRepository extends JpaRepository<Item, UUID> {

    /**
     * Spring reads the method name and builds the query:
     * {@code SELECT ... FROM items WHERE status = ? ORDER BY date_found DESC}.
     *
     * @param status the status to filter by
     * @return matching items, most recently found first
     */
    List<Item> findByStatusOrderByDateFoundDesc(ItemStatus status);

    /**
     * @param status the status to count
     * @return how many items have that status
     */
    long countByStatus(ItemStatus status);

    /**
     * Like the method above, but one page at a time. The {@link Pageable} says which page,
     * how big, and in what order.
     *
     * @param status   the status to filter by
     * @param pageable which page to fetch
     * @return one page of matching items
     */
    Page<Item> findByStatus(ItemStatus status, Pageable pageable);

    /**
     * Lesson 8: for the nightly job. Finds HELD items past their due date in <b>every</b>
     * institution.
     *
     * <p>{@code nativeQuery = true} means this is plain SQL that goes to PostgreSQL as written.
     * Hibernate does not add the {@code @TenantId} filter to plain SQL, which is exactly what this
     * job needs, and exactly why plain SQL needs care everywhere else.
     *
     * @return one row per item: [item id, institution id]
     */
    @Query(value = "SELECT id, institution_id FROM items WHERE status = 'HELD' AND due_date < :today",
            nativeQuery = true)
    List<Object[]> findHeldPastDueInAllInstitutions(@Param("today") LocalDate today);

    /**
     * Lesson 10: the public search. Only items still in the box, in the chosen categories, whose name
     * or description contains the words.
     *
     * <p>This is JPQL (Hibernate's query language, about entities), not SQL, so the {@code @TenantId}
     * filter still applies: only the current institution's items.
     *
     * <p>Hidden items (wallets, cards, IDs) are never in it.
     *
     * @param pattern    a LIKE pattern such as "%umbrella%", already lower case and escaped
     * @param categories which categories, like ["BAG", "OTHER"]
     * @param from       only items found on or after this day
     * @param place      a LIKE pattern for the building or room, or "%" for anywhere
     */
    @Query("""
            SELECT i FROM Item i
            WHERE i.status IN :statuses
              AND i.hidden = false
              AND i.categoryCode IN :categories
              AND i.dateFound >= :from
              AND (LOWER(i.name) LIKE :pattern ESCAPE '\\' OR LOWER(i.description) LIKE :pattern ESCAPE '\\')
              AND (:place = '%'
                   OR LOWER(i.location.building) LIKE :place ESCAPE '\\'
                   OR LOWER(i.location.room) LIKE :place ESCAPE '\\')
            """)
    Page<Item> searchPublic(@Param("statuses") Collection<ItemStatus> statuses,
            @Param("categories") Collection<String> categories, @Param("pattern") String pattern,
            @Param("from") LocalDate from, @Param("place") String place, Pageable pageable);

    /** How many items in these statuses are listed (hidden = false) or kept private (hidden = true). */
    long countByStatusInAndHidden(Collection<ItemStatus> statuses, boolean hidden);

    /** The buildings of the listed items in the box, for the "where" filter. JPQL, so per institution. */
    @Query("""
            SELECT DISTINCT i.location.building FROM Item i
            WHERE i.status IN :statuses AND i.hidden = false AND i.location.building IS NOT NULL
            ORDER BY i.location.building
            """)
    List<String> listedBuildings(@Param("statuses") Collection<ItemStatus> statuses);

    /**
     * Lesson 11: items that could be what someone lost: still in the box, same category, found in a
     * window of dates. Spring builds this one from the method name.
     */
    List<Item> findByStatusInAndCategoryCodeAndDateFoundBetween(Collection<ItemStatus> statuses, String categoryCode,
            LocalDate from, LocalDate to);
}
