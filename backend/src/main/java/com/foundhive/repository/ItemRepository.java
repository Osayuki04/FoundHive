package com.foundhive.repository;

import java.util.List;
import java.util.UUID;

import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
