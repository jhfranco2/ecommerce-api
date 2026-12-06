package com.ecommerce.api.report.infrastructure.adapter.input.rest.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representa un producto incluido en el ranking de ventas.
 */
@Schema(name = "ProductSales")
public record ProductSalesResponse(

        @Schema(example = "1", minimum = "1")
        Long productId,

        @Schema(example = "TEC-001")
        String sku,

        @Schema(example = "Teclado mecánico")
        String name,

        @Schema(example = "25", minimum = "1")
        long unitsSold
) {
}