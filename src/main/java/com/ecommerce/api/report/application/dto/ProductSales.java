package com.ecommerce.api.report.application.dto;

/**
 * Representa las unidades vendidas de un producto.
 */
public record ProductSales(
        Long productId,
        String sku,
        String name,
        long unitsSold
) {
}