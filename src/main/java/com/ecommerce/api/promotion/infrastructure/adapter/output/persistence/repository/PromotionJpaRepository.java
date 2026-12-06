
package com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.repository;

import com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.entity.PromotionEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Gestiona las consultas y persistencia de promociones.
 */
public interface PromotionJpaRepository
        extends JpaRepository<PromotionEntity, Long> {

    /**
     * Adquiere el bloqueo exclusivo de escritura.
     */
    @Query(
            value = """
                    SELECT lock_id
                    FROM promotion_write_lock
                    WHERE lock_id = 1
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<Integer> lockWrites();

    @Query("""
            SELECT COUNT(p)
            FROM PromotionEntity p
            WHERE p.startsAt < :endsAt
              AND p.endsAt > :startsAt
              AND (
                    :excludedId IS NULL
                    OR p.promotionWindowId <> :excludedId
              )
            """)
    long countOverlapping(
            @Param("startsAt") LocalDateTime startsAt,
            @Param("endsAt") LocalDateTime endsAt,
            @Param("excludedId") Long excludedId
    );

    @Query("""
            SELECT p
            FROM PromotionEntity p
            WHERE p.startsAt <= :instant
              AND p.endsAt > :instant
            """)
    Optional<PromotionEntity> findActiveAt(
            @Param("instant") LocalDateTime instant
    );
}
