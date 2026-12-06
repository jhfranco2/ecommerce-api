
package com.ecommerce.api.promotion.infrastructure.adapter.input.rest.request;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Set;

/**
 * Representa la configuración completa de una ventana promocional.
 */
@Schema(
        name = "PromotionInput",
        additionalProperties = Schema.AdditionalPropertiesValue.FALSE,
        requiredProperties = {
                "name",
                "startsAt",
                "endsAt",
                "standardDiscountPct",
                "randomDiscountPct",
                "frequentCustomerDiscountPct"
        }
)
public record PromotionRequest(

        @Schema(
                example = "Promoción de diciembre",
                minLength = 1,
                maxLength = 120
        )
        String name,

        @Schema(
                format = "date-time",
                example = "2026-12-01T00:00:00-05:00",
                description = "Inicio inclusivo."
        )
        Instant startsAt,

        @Schema(
                format = "date-time",
                example = "2027-01-01T00:00:00-05:00",
                description = "Fin exclusivo."
        )
        Instant endsAt,

        @Schema(
                example = "10",
                minimum = "0",
                maximum = "100",
                multipleOf = 0.01
        )
        BigDecimal standardDiscountPct,

        @Schema(
                example = "50",
                minimum = "0",
                maximum = "100",
                multipleOf = 0.01
        )
        BigDecimal randomDiscountPct,

        @Schema(
                example = "5",
                minimum = "0",
                maximum = "100",
                multipleOf = 0.01
        )
        BigDecimal frequentCustomerDiscountPct
) {

    private static final Set<String> ALLOWED_FIELDS = Set.of(
            "name",
            "startsAt",
            "endsAt",
            "standardDiscountPct",
            "randomDiscountPct",
            "frequentCustomerDiscountPct"
    );

    /**
     * Interpreta el JSON sin realizar conversiones implícitas
     * de números, textos o fechas.
     */
    public static PromotionRequest from(JsonNode body) {

        if (body == null || !body.isObject()) {

            throw invalidRequest(
                    "La solicitud debe ser un objeto JSON."
            );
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

        return new PromotionRequest(
                readText(body, "name"),
                readDate(body, "startsAt"),
                readDate(body, "endsAt"),
                readPercentage(body, "standardDiscountPct"),
                readPercentage(body, "randomDiscountPct"),
                readPercentage(body, "frequentCustomerDiscountPct")
        );
    }

    private static String readText(
            JsonNode body,
            String field
    ) {

        JsonNode value = body.get(field);

        if (value == null
                || !value.isTextual()
                || value.textValue().isBlank()) {

            throw invalidRequest(
                    "El campo " + field + " es obligatorio."
            );
        }

        return value.textValue();
    }

    private static Instant readDate(
            JsonNode body,
            String field
    ) {

        String value = readText(body, field);

        try {

            return OffsetDateTime.parse(value).toInstant();

        } catch (DateTimeParseException exception) {

            throw invalidRequest(
                    "El campo " + field
                            + " debe incluir una fecha y zona horaria válidas."
            );
        }
    }

    private static BigDecimal readPercentage(
            JsonNode body,
            String field
    ) {

        JsonNode value = body.get(field);

        if (value == null || !value.isNumber()) {

            throw invalidRequest(
                    "El campo " + field + " debe ser numérico."
            );
        }

        return value.decimalValue();
    }

    private static BusinessException invalidRequest(String message) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
