package com.ecommerce.api.order.domain.model;

import java.util.List;

/**
 * Representa una orden completa con sus líneas de compra.
 */
public record Order(
        OrderSummary summary,
        List<OrderItem> items
) {

    public Order {
        items = List.copyOf(items);
    }
}