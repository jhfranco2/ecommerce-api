
package com.ecommerce.api.product.infrastructure.adapter.input.rest.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Representa la información comercial de un producto
 * y sus existencias disponibles en el catálogo.
 *
 * @param productId identificador del producto
 * @param sku código comercial único
 * @param name nombre comercial
 * @param description descripción opcional
 * @param currentPrice precio de venta vigente
 * @param active estado del producto
 * @param availableStock unidades disponibles
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(
        name = "Product",
        description = "Información comercial y disponibilidad de un producto."
)
public record ProductResponse(

        @Schema(
                description = "Identificador único del producto.",
                example = "1",
                minimum = "1"
        )
        Long productId,

        @Schema(
                description = "Código comercial único.",
                example = "TEC-001",
                maxLength = 64,
                minLength = 1
        )
        String sku,

        @Schema(
                description = "Nombre comercial del producto.",
                example = "Teclado mecánico",
                maxLength = 150,
                minLength = 1
        )
        String name,

        @Schema(
                description = "Descripción comercial del producto.",
                example = "Teclado mecánico con iluminación RGB.",
                nullable = true
        )
        String description,

        @Schema(
                description = "Precio de venta vigente en pesos colombianos (COP).",
                example = "80000.00",
                minimum = "0",
                maximum = "999999999999.99",
                multipleOf = 0.01
        )
        BigDecimal currentPrice,

        @Schema(
                description = "Indica si el producto está activo en el catálogo.",
                example = "true"
        )
        boolean active,

        @Schema(
                description = "Cantidad de unidades disponibles en inventario.",
                example = "20",
                minimum = "0"
        )
        int availableStock
) {
}
