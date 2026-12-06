package com.ecommerce.api.order.infrastructure.adapter.input.rest.response;

import com.ecommerce.api.order.domain.model.OrderType;
import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Representa la información general de una orden.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(name = "OrderSummary")
public record OrderSummaryResponse(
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
        BigDecimal total
) {
}