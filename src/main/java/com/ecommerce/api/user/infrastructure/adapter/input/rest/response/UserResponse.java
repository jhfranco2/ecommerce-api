package com.ecommerce.api.user.infrastructure.adapter.input.rest.response;

import com.ecommerce.api.user.domain.model.RoleName;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Representación pública de una cuenta de usuario.
 */
@Schema(
        name = "User",
        description = "Información pública de una cuenta."
)
public record UserResponse(

        @Schema(example = "1")
        Long userId,

        @Schema(example = "María Pérez")
        String name,

        @Schema(example = "maria@example.test")
        String email,

        @Schema(example = "CUSTOMER")
        RoleName roleName,

        @Schema(example = "true")
        boolean active,

        @Schema(example = "2026-12-06T17:00:00Z")
        Instant createdAt
) {
}