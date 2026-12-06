package com.ecommerce.api.report.infrastructure.adapter.input.rest.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representa un comprador incluido en el ranking
 * de frecuencia de compras.
 */
@Schema(name = "CustomerFrequency")
public record CustomerFrequencyResponse(

        @Schema(example = "2", minimum = "1")
        Long userId,

        @Schema(example = "María Pérez")
        String name,

        @Schema(example = "8", minimum = "1")
        long orderCount
) {
}