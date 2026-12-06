
package com.ecommerce.api.shared.infrastructure.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Representa una respuesta de error conforme al contrato
 * de la API y al formato Problem Details.
 */
public record ErrorResponse(
        String type,
        String title,
        int status,
        String detail,
        String instance,
        String code,

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        List<FieldViolation> violations
) {
}
