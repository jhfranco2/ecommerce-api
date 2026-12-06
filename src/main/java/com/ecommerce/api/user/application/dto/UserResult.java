package com.ecommerce.api.user.application.dto;

import com.ecommerce.api.user.domain.model.RoleName;

import java.time.Instant;
import com.ecommerce.api.user.domain.model.UserAccount;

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

    /**
     * Construye una representación pública de la cuenta,
     * excluyendo las credenciales almacenadas.
     */
    public static UserResult from(UserAccount user) {

        return new UserResult(
                user.userId(),
                user.name(),
                user.email(),
                user.roleName(),
                user.active(),
                user.createdAt()
        );
    }
}