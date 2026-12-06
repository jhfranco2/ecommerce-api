package com.ecommerce.api.auth.infrastructure.adapter.input.rest.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Representa las credenciales de inicio de sesión.
 */
@Schema(
        name = "Login",
        description = "Credenciales de acceso.",
        additionalProperties = Schema.AdditionalPropertiesValue.FALSE
)
public record LoginRequest(

        @NotBlank(message = "El correo es obligatorio.")
        @Email(message = "El correo electrónico es inválido.")
        @Size(max = 254)
        @Schema(example = "maria@example.test")
        String email,

        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(max = 72)
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @Schema(
                format = "password",
                accessMode = Schema.AccessMode.WRITE_ONLY
        )
        String password
) {

    @Override
    public String toString() {
        return "LoginRequest[datos protegidos]";
    }
}