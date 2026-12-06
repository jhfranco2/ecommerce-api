package com.ecommerce.api.order.domain.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Representa la información general y financiera
 * de una orden registrada.
 */
public record OrderSummary(
        Long orderId,
        Long userId,
        Instant placedAt,
        OrderType orderType,
        Long promotionWindowId,
        BigDecimal subtotal,
        BigDecimal appliedBaseDiscountPct,
        BigDecimal appliedFrequentDiscountPct,
        BigDecimal discountAmount,
        BigDecimal total
) {
}