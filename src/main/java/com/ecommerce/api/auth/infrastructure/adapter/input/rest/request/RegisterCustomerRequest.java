
package com.ecommerce.api.auth.infrastructure.adapter.input.rest.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Representa la solicitud pública de registro
 * de una cuenta de cliente.
 */
@Schema(
        name = "Registration",
        description = "Datos para registrar una cuenta de cliente.",
        additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
public record RegisterCustomerRequest(

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 150)
        @Schema(example = "María Pérez")
        String name,

        @NotBlank(message = "El correo es obligatorio.")
        @Email(message = "El correo electrónico es inválido.")
        @Size(max = 254)
        @Schema(example = "maria@example.test")
        String email,

        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 12, max = 72)
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Schema(
                description = "Contraseña de al menos 12 caracteres y máximo 72 bytes UTF-8.",
                format = "password",
                accessMode = Schema.AccessMode.WRITE_ONLY
        )
        String password
) {

    @Override
    public String toString() {
        return "RegisterCustomerRequest[datos protegidos]";
    }
}
