package com.ecommerce.api.promotion.infrastructure.adapter.input.rest.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Representa una ventana promocional registrada.
 */
@Schema(
        name = "Promotion",
        requiredProperties = {
                "promotionWindowId",
                "name",
                "startsAt",
                "endsAt",
                "standardDiscountPct",
                "randomDiscountPct",
                "frequentCustomerDiscountPct"
        }
)
public record PromotionResponse(

        @Schema(example = "1", minimum = "1")
        Long promotionWindowId,

        @Schema(example = "Promoción de diciembre")
        String name,

        @Schema(example = "2026-12-01T05:00:00Z")
        Instant startsAt,

        @Schema(example = "2027-01-01T05:00:00Z")
        Instant endsAt,

        @Schema(example = "10", minimum = "0", maximum = "100")
        BigDecimal standardDiscountPct,

        @Schema(example = "50", minimum = "0", maximum = "100")
        BigDecimal randomDiscountPct,

        @Schema(example = "5", minimum = "0", maximum = "100")
        BigDecimal frequentCustomerDiscountPct
) {
}