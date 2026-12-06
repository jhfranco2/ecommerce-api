
package com.ecommerce.api.product.application.dto;

import java.math.BigDecimal;

/**
 * Transporta la información requerida para ejecutar
 * el caso de uso de creación de un producto.
 *
 * @param sku código comercial del producto
 * @param name nombre comercial
 * @param description descripción opcional
 * @param currentPrice precio de venta inicial
 * @param actorId identificador del usuario responsable
 */
public record CreateProductCommand(
        String sku,
        String name,
        String description,
        BigDecimal currentPrice,
        Long actorId
) {
}
