
package com.ecommerce.api.product.application.dto;

import java.util.List;

/**
 * Representa una página de productos con sus
 * existencias y metadatos de paginación.
 */
public record ProductPage(
        List<ProductResult> items,
        int page,
        int size,
        long totalElements
) {

    public ProductPage {
        items = List.copyOf(items);
    }
}
