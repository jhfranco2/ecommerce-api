package com.ecommerce.api.order.application.dto;

import com.ecommerce.api.order.domain.model.OrderSummary;

import java.util.List;

/**
 * Representa una consulta paginada de órdenes.
 */
public record OrderPage(
        List<OrderSummary> items,
        int page,
        int size,
        long totalElements
) {

    public OrderPage {
        items = List.copyOf(items);
    }
}