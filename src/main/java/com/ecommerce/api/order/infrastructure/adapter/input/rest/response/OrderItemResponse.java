package com.ecommerce.api.order.infrastructure.adapter.input.rest.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Representa una línea histórica de compra.
 */
@Schema(name = "OrderItem")
public record OrderItemResponse(
        Long orderItemId,
        Long productId,
        int quantity,
        BigDecimal unitSalePrice
) {
}