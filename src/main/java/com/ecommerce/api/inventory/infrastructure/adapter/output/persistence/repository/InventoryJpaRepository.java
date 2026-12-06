
package com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.repository;

import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.entity.InventoryEntity;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Gestiona la persistencia de las existencias.
 */
public interface InventoryJpaRepository
        extends JpaRepository<InventoryEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT i
            FROM InventoryEntity i
            WHERE i.productId = :productId
            """)
    Optional<InventoryEntity> findByProductIdForUpdate(
            @Param("productId") Long productId
    );

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE InventoryEntity i
            SET i.availableStock = :availableStock
            WHERE i.productId = :productId
            """)
    int updateStock(
            @Param("productId") Long productId,
            @Param("availableStock") int availableStock
    );
}
