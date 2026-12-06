package com.ecommerce.api.auth.infrastructure.adapter.input.rest.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representa el token entregado al cliente autenticado.
 */
@Schema(
        name = "Token",
        description = "Token de acceso y vigencia."
)
public record TokenResponse(

        @Schema(description = "Token JWT firmado.")
        String accessToken,

        @Schema(example = "Bearer")
        String tokenType,

        @Schema(
                description = "Vigencia del token en segundos.",
                example = "3600",
                minimum = "1"
        )
        long expiresIn
) {

    @Override
    public String toString() {
        return "TokenResponse[token protegido]";
    }
}