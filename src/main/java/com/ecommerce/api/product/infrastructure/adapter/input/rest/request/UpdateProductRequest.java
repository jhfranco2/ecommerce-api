
package com.ecommerce.api.product.infrastructure.adapter.input.rest.request;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.Iterator;
import java.util.Set;

/**
 * Representa los campos modificables de un producto.
 */
@Schema(
        name = "ProductPatch",
        description = "Datos para actualizar parcialmente un producto.",
        minProperties = 1,
        additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
public record UpdateProductRequest(

        @Schema(
                description = "Nuevo código comercial.",
                example = "TEC-002",
                minLength = 1,
                maxLength = 64
        )
        String sku,

        @Schema(
                description = "Nuevo nombre comercial.",
                example = "Teclado inalámbrico",
                minLength = 1,
                maxLength = 150
        )
        String name,

        @Schema(
                description = "Nueva descripción. Admite null para eliminarla.",
                nullable = true
        )
        String description,

        @Schema(hidden = true)
        boolean descriptionPresent,

        @Schema(
                description = "Nuevo precio de venta en pesos colombianos.",
                minimum = "0",
                maximum = "999999999999.99",
                multipleOf = 0.01,
                example = "95000.00"
        )
        BigDecimal currentPrice,

        @Schema(
                description = "Nuevo estado del producto.",
                example = "true"
        )
        Boolean active
) {

    private static final Set<String> ALLOWED_FIELDS = Set.of(
            "sku",
            "name",
            "description",
            "currentPrice",
            "active"
    );

    /**
     * Interpreta los campos presentes en la solicitud PATCH.
     *
     * @param body contenido JSON recibido
     * @return solicitud de actualización tipada
     */
    public static UpdateProductRequest from(JsonNode body) {

        if (body == null || !body.isObject() || body.isEmpty()) {
            throw invalidRequest(
                    "Debe proporcionar un objeto con al menos un campo."
            );
        }

        Iterator<String> fields = body.fieldNames();

        while (fields.hasNext()) {

            String field = fields.next();

            if (!ALLOWED_FIELDS.contains(field)) {
                throw invalidRequest(
                        "Campo no permitido: " + field
                );
            }
        }

        return new UpdateProductRequest(
                readText(body, "sku", false, 64),
                readText(body, "name", false, 150),
                readText(body, "description", true, Integer.MAX_VALUE),
                body.has("description"),
                readPrice(body),
                readActive(body)
        );
    }

    private static String readText(
            JsonNode body,
            String field,
            boolean nullable,
            int maxLength
    ) {

        JsonNode value = body.get(field);

        if (value == null) {
            return null;
        }

        if (nullable && value.isNull()) {
            return null;
        }

        if (!value.isTextual()) {
            throw invalidRequest(
                    "El campo " + field + " debe ser un texto válido."
            );
        }

        String text = value.textValue();

        if (text.length() > maxLength
                || (!nullable && text.isBlank())) {

            throw invalidRequest(
                    "El campo " + field + " contiene un valor inválido."
            );
        }

        return text;
    }

    private static BigDecimal readPrice(JsonNode body) {

        JsonNode value = body.get("currentPrice");

        if (value == null) {
            return null;
        }

        if (!value.isNumber()) {
            throw invalidRequest(
                    "El precio debe ser un valor numérico."
            );
        }

        return value.decimalValue();
    }

    private static Boolean readActive(JsonNode body) {

        JsonNode value = body.get("active");

        if (value == null) {
            return null;
        }

        if (!value.isBoolean()) {
            throw invalidRequest(
                    "El estado activo debe ser un valor booleano."
            );
        }

        return value.booleanValue();
    }

    private static BusinessException invalidRequest(String message) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
