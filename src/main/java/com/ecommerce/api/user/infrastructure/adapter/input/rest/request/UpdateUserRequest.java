
package com.ecommerce.api.user.infrastructure.adapter.input.rest.request;

import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.user.domain.model.RoleName;

import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.util.Iterator;
import java.util.Set;

/**
 * Representa los atributos administrativos modificables
 * de una cuenta de usuario.
 */
@Schema(
        name = "UserPatch",
        description = "Datos para actualizar parcialmente una cuenta.",
        minProperties = 1,
        additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
public record UpdateUserRequest(

        @Schema(
                description = "Nuevo nombre del usuario.",
                example = "María Pérez",
                minLength = 1,
                maxLength = 150
        )
        String name,

        @Email(message = "El correo electrónico es inválido.")
        @Size(max = 254)
        @Schema(
                description = "Nuevo correo electrónico.",
                example = "maria@example.test",
                format = "email"
        )
        String email,

        @Schema(
                description = "Nuevo rol de la cuenta.",
                example = "CUSTOMER"
        )
        RoleName roleName,

        @Schema(
                description = "Estado de disponibilidad de la cuenta.",
                example = "true"
        )
        Boolean active
) {

    private static final Set<String> ALLOWED_FIELDS = Set.of(
            "name",
            "email",
            "roleName",
            "active"
    );

    /**
     * Interpreta los campos presentes en la solicitud.
     */
    public static UpdateUserRequest from(JsonNode body) {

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

        return new UpdateUserRequest(
                readText(body, "name", 150),
                readText(body, "email", 254),
                readRole(body),
                readActive(body)
        );
    }

    private static String readText(
            JsonNode body,
            String field,
            int maxLength
    ) {

        JsonNode value = body.get(field);

        if (value == null) {
            return null;
        }

        if (!value.isTextual()
                || value.textValue().isBlank()
                || value.textValue().length() > maxLength) {

            throw invalidRequest(
                    "El campo " + field + " contiene un valor inválido."
            );
        }

        return value.textValue().strip();
    }

    private static RoleName readRole(JsonNode body) {

        String role = readText(body, "roleName", 20);

        if (role == null) {
            return null;
        }

        try {

            return RoleName.valueOf(role);

        } catch (IllegalArgumentException exception) {

            throw invalidRequest(
                    "El rol debe ser CUSTOMER o ADMIN."
            );
        }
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

    private static BusinessException invalidRequest(
            String message
    ) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
