package com.ecommerce.api.inventory.application.dto;

import com.ecommerce.api.inventory.domain.model.MovementType;

/**
 * Contiene los datos de registro de un movimiento administrativo.
 */
public record CreateMovementCommand(
        Long productId,
        Long actorId,
        MovementType movementType,
        Integer quantityChange,
        String reason
) {
}