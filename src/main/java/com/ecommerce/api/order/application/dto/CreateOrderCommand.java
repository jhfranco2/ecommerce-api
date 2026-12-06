package com.ecommerce.api.order.application.dto;

import com.ecommerce.api.order.domain.model.OrderType;

import java.util.List;

/**
 * Contiene los datos necesarios para registrar una compra.
 */
public record CreateOrderCommand(
        Long userId,
        OrderType orderType,
        List<Item> items
) {

    /**
     * Representa un producto solicitado por el comprador.
     */
    public record Item(
            Long productId,
            Integer quantity
    ) {
    }
}