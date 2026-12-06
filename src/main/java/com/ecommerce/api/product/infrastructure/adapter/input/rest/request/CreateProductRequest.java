
package com.ecommerce.api.product.infrastructure.adapter.input.rest.request;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Representa la solicitud HTTP para registrar
 * un producto en el catálogo comercial.
 *
 * @param sku código comercial único
 * @param name nombre comercial del producto
 * @param description descripción opcional
 * @param currentPrice precio de venta inicial
 */
@Schema(description = "Datos requeridos para crear un producto.")
public record CreateProductRequest(

        @NotBlank(message = "El SKU es obligatorio.")
        @Size(
                max = 64,
                message = "El SKU no puede superar los 64 caracteres."
        )
        @Schema(
                description = "Código comercial único del producto.",
                example = "TEC-001"
        )
        String sku,

        @NotBlank(message = "El nombre del producto es obligatorio.")
        @Size(
                max = 150,
                message = "El nombre no puede superar los 150 caracteres."
        )
        @Schema(
                description = "Nombre comercial del producto.",
                example = "Teclado mecánico"
        )
        String name,

        @Schema(
                description = "Descripción comercial opcional.",
                example = "Teclado mecánico con iluminación RGB.",
                nullable = true
        )
        String description,

        @NotNull(message = "El precio es obligatorio.")
        @DecimalMin(
                value = "0.00",
                message = "El precio no puede ser negativo."
        )
        @DecimalMax(
                value = "999999999999.99",
                message = "El precio supera el valor máximo permitido."
        )
        @Schema(
                description = "Precio de venta en pesos colombianos "
                        + "(COP), con máximo dos decimales.",
                example = "80000.00",
                multipleOf = 0.01
        )
        BigDecimal currentPrice
) {
}
