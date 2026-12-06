package com.ecommerce.api.user.application.dto;

import com.ecommerce.api.user.domain.model.RoleName;

import java.time.Instant;

/**
 * Contiene los datos públicos de una cuenta.
 * Excluye cualquier información de autenticación.
 */
public record UserResult(
        Long userId,
        String name,
        String email,
        RoleName roleName,
        boolean active,
        Instant createdAt
) {
}