package com.ecommerce.api.inventory.application.port.output;

import com.ecommerce.api.inventory.application.dto.MovementPage;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;

import java.util.Optional;

/**
 * Define las operaciones de persistencia de saldos
 * y movimientos de inventario.
 */
public interface InventoryRepositoryPort {

    Optional<Inventory> findByProductId(Long productId);

    Optional<Inventory> findByProductIdForUpdate(Long productId);

    void updateStock(Inventory inventory);

    InventoryMovement saveMovement(InventoryMovement movement);

    MovementPage findMovements(Long productId, int page, int size);
}