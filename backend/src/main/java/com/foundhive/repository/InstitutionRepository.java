package com.foundhive.repository;

import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.Institution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstitutionRepository extends JpaRepository<Institution, UUID> {

    Optional<Institution> findBySlug(String slug);

    boolean existsBySlug(String slug);

    /** Lesson 10: find the institution behind a QR code. */
    Optional<Institution> findByPublicCode(String publicCode);

    /** One row of the public directory. Spring Data fills it from the query's column aliases. */
    interface DirectoryRow {
        String getName();

        String getPublicCode();

        long getItemsInTheBox();
    }

    /**
     * The public directory: institutions whose owner has confirmed their email, A to Z, with how many
     * items are waiting in each box.
     *
     * <p>Native SQL on purpose: it counts items across every institution, which a normal query can't do
     * because {@code @TenantId} would limit it to one institution.
     *
     * @param pattern a LIKE pattern for the name, like "%library%" (use "%" for everything)
     */
    @Query(value = """
            SELECT i.name AS name, i.public_code AS publicCode,
                   (SELECT count(*) FROM items it
                     WHERE it.institution_id = i.id AND it.status IN ('HELD', 'OVERDUE')) AS itemsInTheBox
              FROM institutions i
             WHERE lower(i.name) LIKE :pattern ESCAPE '\\'
               AND EXISTS (SELECT 1 FROM users u
                            WHERE u.institution_id = i.id AND u.role = 'OWNER' AND u.email_verified_at IS NOT NULL)
             ORDER BY lower(i.name), i.id
            """,
            countQuery = """
            SELECT count(*) FROM institutions i
             WHERE lower(i.name) LIKE :pattern ESCAPE '\\'
               AND EXISTS (SELECT 1 FROM users u
                            WHERE u.institution_id = i.id AND u.role = 'OWNER' AND u.email_verified_at IS NOT NULL)
            """,
            nativeQuery = true)
    Page<DirectoryRow> directory(@Param("pattern") String pattern, Pageable pageable);
}
