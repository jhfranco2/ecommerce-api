package com.ecommerce.api.order.infrastructure.adapter.input.rest.response;

import com.ecommerce.api.order.domain.model.OrderType;
import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Representa una orden completa con sus líneas y descuentos.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(name = "Order")
public record OrderResponse(
        Long orderId,
        Long userId,
        Instant placedAt,
        OrderType orderType,

        @Schema(nullable = true)
        Long promotionWindowId,

        BigDecimal subtotal,
        BigDecimal appliedBaseDiscountPct,
        BigDecimal appliedFrequentDiscountPct,
        BigDecimal discountAmount,
        BigDecimal total,

        List<OrderItemResponse> items
) {
}