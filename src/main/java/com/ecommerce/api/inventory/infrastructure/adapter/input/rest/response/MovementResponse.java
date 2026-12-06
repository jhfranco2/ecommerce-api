package com.ecommerce.api.inventory.infrastructure.adapter.input.rest.response;

import com.ecommerce.api.inventory.domain.model.MovementType;
import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Representa un movimiento registrado en el inventario.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(name = "Movement")
public record MovementResponse(

        @Schema(example = "1", minimum = "1")
        Long movementId,

        @Schema(example = "1", minimum = "1")
        Long productId,

        @Schema(nullable = true, minimum = "1")
        Long orderItemId,

        @Schema(example = "1", nullable = true, minimum = "1")
        Long userId,

        @Schema(example = "RECEIPT")
        MovementType movementType,

        @Schema(example = "20")
        int quantityChange,

        @Schema(
                example = "Recepción de mercancía",
                nullable = true
        )
        String reason,

        @Schema(example = "2026-12-06T18:00:00Z")
        Instant occurredAt
) {
}