
package com.ecommerce.api.inventory.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;

/**
 * Representa las existencias disponibles de un producto.
 */
public record Inventory(
        Long productId,
        int availableStock
) {

    public Inventory {

        if (productId == null || productId <= 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El identificador del producto es inválido."
            );
        }

        if (availableStock < 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "El inventario no puede ser negativo."
            );
        }
    }

    /**
     * Aplica una variación al saldo disponible.
     *
     * @param quantityChange unidades que ingresan o salen
     * @return inventario con el nuevo saldo
     */
    public Inventory applyMovement(int quantityChange) {

        if (quantityChange == 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "La variación debe ser distinta de cero."
            );
        }

        long newStock = (long) availableStock + quantityChange;

        if (newStock < 0) {
            throw new ConflictException(
                    "No existen unidades suficientes en inventario."
            );
        }

        if (newStock > Integer.MAX_VALUE) {
            throw new ConflictException(
                    "El saldo supera el máximo permitido."
            );
        }

        return new Inventory(
                productId,
                (int) newStock
        );
    }
}
