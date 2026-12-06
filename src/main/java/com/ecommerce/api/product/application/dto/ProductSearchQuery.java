
package com.ecommerce.api.product.application.dto;

import java.math.BigDecimal;

/**
 * Agrupa los criterios de búsqueda y paginación
 * del catálogo comercial.
 */
public record ProductSearchQuery(
        String sku,
        String name,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Boolean inStock,
        boolean includeInactive,
        int page,
        int size
) {
}
