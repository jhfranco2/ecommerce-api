package com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.repository;

import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.entity.InventoryMovementEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Gestiona el historial de movimientos de inventario.
 */
public interface InventoryMovementJpaRepository
        extends JpaRepository<InventoryMovementEntity, Long> {

    Page<InventoryMovementEntity> findByProductId(
            Long productId,
            Pageable pageable
    );
}