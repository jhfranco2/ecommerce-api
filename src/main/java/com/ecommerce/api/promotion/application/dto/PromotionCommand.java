package com.ecommerce.api.promotion.application.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Contiene los parámetros de configuración de una promoción.
 */
public record PromotionCommand(
        String name,
        Instant startsAt,
        Instant endsAt,
        BigDecimal standardDiscountPct,
        BigDecimal randomDiscountPct,
        BigDecimal frequentCustomerDiscountPct,
        Long actorId
) {
}