
package com.ecommerce.api.inventory.infrastructure.adapter.input.rest.request;

import com.ecommerce.api.inventory.domain.model.MovementType;
import com.ecommerce.api.shared.domain.exception.BusinessException;

import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;

/**
 * Representa una solicitud de entrada o ajuste de inventario.
 */
@Schema(
        name = "MovementCreate",
        description = "Datos para registrar un movimiento administrativo.",
        additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
public record CreateMovementRequest(

        @Schema(
                description = "Tipo de movimiento administrativo.",
                allowableValues = {"RECEIPT", "ADJUSTMENT"},
                example = "RECEIPT",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        MovementType movementType,

        @Schema(
                description = "Variación de unidades disponibles.",
                example = "20",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Integer quantityChange,

        @Schema(
                description = "Motivo del movimiento.",
                example = "Recepción de mercancía",
                minLength = 1,
                maxLength = 255,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String reason
) {

    private static final Set<String> ALLOWED_FIELDS = Set.of(
            "movementType",
            "quantityChange",
            "reason"
    );

    /**
     * Valida e interpreta el contenido de la solicitud.
     */
    public static CreateMovementRequest from(JsonNode body) {

        if (body == null || !body.isObject()) {
            throw invalidRequest("La solicitud debe ser un objeto JSON.");
        }

        var fields = body.fieldNames();

        while (fields.hasNext()) {

            String field = fields.next();

            if (!ALLOWED_FIELDS.contains(field)) {
                throw invalidRequest(
                        "Campo no permitido: " + field
                );
            }
        }

        JsonNode type = body.get("movementType");
        JsonNode quantity = body.get("quantityChange");
        JsonNode reason = body.get("reason");

        if (type == null || !type.isTextual()) {
            throw invalidRequest("El tipo de movimiento es obligatorio.");
        }

        MovementType movementType = switch (type.textValue()) {

            case "RECEIPT" -> MovementType.RECEIPT;
            case "ADJUSTMENT" -> MovementType.ADJUSTMENT;

            default -> throw invalidRequest(
                    "El tipo debe ser RECEIPT o ADJUSTMENT."
            );
        };

        if (quantity == null
                || !quantity.isIntegralNumber()
                || !quantity.canConvertToInt()) {

            throw invalidRequest(
                    "La cantidad debe ser un número entero válido."
            );
        }

        if (reason == null
                || !reason.isTextual()
                || reason.textValue().isBlank()
                || reason.textValue().length() > 255) {

            throw invalidRequest(
                    "El motivo debe contener entre 1 y 255 caracteres."
            );
        }

        return new CreateMovementRequest(
                movementType,
                quantity.intValue(),
                reason.textValue()
        );
    }

    private static BusinessException invalidRequest(String message) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
