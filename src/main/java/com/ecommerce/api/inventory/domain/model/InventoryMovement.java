
package com.ecommerce.api.inventory.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import java.time.Instant;

/**
 * Representa una variación histórica del inventario.
 */
public record InventoryMovement(
        Long movementId,
        Long productId,
        Long orderItemId,
        Long userId,
        MovementType movementType,
        int quantityChange,
        String reason,
        Instant occurredAt
) {

    public InventoryMovement {

        if ((movementId != null && movementId <= 0)
                || productId == null || productId <= 0
                || (userId != null && userId <= 0)
                || (orderItemId != null && orderItemId <= 0)
                || movementType == null
                || occurredAt == null) {

            throw invalidRequest(
                    "Los datos del movimiento son inválidos."
            );
        }

        switch (movementType) {

            case RECEIPT -> {
                if (quantityChange <= 0 || orderItemId != null) {
                    throw invalidRequest(
                            "Una entrada requiere una cantidad positiva."
                    );
                }
            }

            case ADJUSTMENT -> {
                if (quantityChange == 0 || orderItemId != null) {
                    throw invalidRequest(
                            "Un ajuste requiere una variación distinta de cero."
                    );
                }
            }

            case SALE -> {
                if (quantityChange >= 0 || orderItemId == null) {
                    throw invalidRequest(
                            "Una venta requiere una salida asociada a una orden."
                    );
                }
            }
        }

        if (reason != null && reason.length() > 255) {
            throw invalidRequest(
                    "El motivo no puede superar los 255 caracteres."
            );
        }
    }

    /**
     * Construye un movimiento administrativo.
     */
    public static InventoryMovement createAdministrative(
            Long productId,
            Long userId,
            MovementType movementType,
            int quantityChange,
            String reason,
            Instant occurredAt
    ) {

        if (movementType == MovementType.SALE) {
            throw invalidRequest(
                    "Las ventas deben generarse mediante una orden."
            );
        }

        if (userId == null || userId <= 0) {
            throw invalidRequest(
                    "El usuario responsable es obligatorio."
            );
        }

        if (reason == null || reason.isBlank()) {
            throw invalidRequest(
                    "El motivo del movimiento es obligatorio."
            );
        }

        return new InventoryMovement(
                null,
                productId,
                null,
                userId,
                movementType,
                quantityChange,
                reason.strip(),
                occurredAt
        );
    }

    private static BusinessException invalidRequest(String message) {
        return new BusinessException("INVALID_REQUEST", message);
    }
}
