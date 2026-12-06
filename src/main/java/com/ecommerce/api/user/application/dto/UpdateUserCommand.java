package com.ecommerce.api.user.application.dto;

import com.ecommerce.api.user.domain.model.RoleName;

/**
 * Contiene los atributos enviados para actualizar
 * parcialmente una cuenta de usuario.
 */
public record UpdateUserCommand(
        Long userId,
        String name,
        String email,
        RoleName roleName,
        Boolean active,
        Long actorId
) {
}