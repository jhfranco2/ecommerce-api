
package com.ecommerce.api.product.application.dto;

import java.math.BigDecimal;

/**
 * Contiene los datos necesarios para actualizar
 * parcialmente un producto del catálogo comercial.
 */
public record UpdateProductCommand(
        Long productId,
        String sku,
        String name,
        String description,
        boolean descriptionPresent,
        BigDecimal currentPrice,
        Boolean active,
        Long actorId
) {
}
