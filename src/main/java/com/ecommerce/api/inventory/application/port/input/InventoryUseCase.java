package com.ecommerce.api.inventory.application.port.input;

import com.ecommerce.api.inventory.application.dto.CreateMovementCommand;
import com.ecommerce.api.inventory.application.dto.MovementPage;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;

/**
 * Define las operaciones administrativas de inventario.
 */
public interface InventoryUseCase {

    Inventory getInventory(Long productId);

    MovementPage listMovements(Long productId, int page, int size);

    InventoryMovement createMovement(CreateMovementCommand command);
}