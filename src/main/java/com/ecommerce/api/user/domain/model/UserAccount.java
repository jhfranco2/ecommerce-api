
package com.ecommerce.api.user.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import java.time.Instant;
import java.util.Locale;

/**
 * Representa una cuenta de usuario y su estado
 * dentro del sistema de comercio electrónico.
 */
public record UserAccount(
        Long userId,
        String name,
        String email,
        String passwordHash,
        RoleName roleName,
        boolean active,
        Instant createdAt
) {

    public UserAccount {

        if (userId != null && userId <= 0) {
            throw invalidRequest(
                    "El identificador del usuario es inválido."
            );
        }

        if (name == null || name.isBlank()
                || name.strip().length() > 150) {

            throw invalidRequest(
                    "El nombre debe contener entre 1 y 150 caracteres."
            );
        }

        name = name.strip();
        email = normalizeEmail(email);

        if (passwordHash == null
                || passwordHash.isBlank()
                || passwordHash.length() > 255) {

            throw invalidRequest(
                    "La credencial almacenada es inválida."
            );
        }

        if (roleName == null || createdAt == null) {
            throw invalidRequest(
                    "El rol y la fecha de creación son obligatorios."
            );
        }
    }

    /**
     * Construye una nueva cuenta de cliente.
     */
    public static UserAccount createCustomer(
            String name,
            String email,
            String passwordHash,
            Instant createdAt
    ) {

        return new UserAccount(
                null,
                name,
                email,
                passwordHash,
                RoleName.CUSTOMER,
                true,
                createdAt
        );
    }

    /**
     * Normaliza el correo utilizado como identificador
     * de acceso a la cuenta.
     */
    public static String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw invalidRequest(
                    "El correo electrónico es obligatorio."
            );
        }

        String normalized = email.strip()
                .toLowerCase(Locale.ROOT);

        int separator = normalized.indexOf('@');

        if (normalized.length() > 254
                || separator <= 0
                || separator != normalized.lastIndexOf('@')
                || separator == normalized.length() - 1
                || normalized.chars().anyMatch(Character::isWhitespace)) {

            throw invalidRequest(
                    "El correo electrónico es inválido."
            );
        }

        return normalized;
    }

    /**
     * Actualiza los atributos administrativos de la cuenta,
     * conservando su identidad y credenciales.
     */
    public UserAccount update(
            String name,
            String email,
            RoleName roleName,
            boolean active
    ) {
        return new UserAccount(
                userId,
                name,
                email,
                passwordHash,
                roleName,
                active,
                createdAt
        );
    }

    /**
     * Desactiva la cuenta conservando su información histórica.
     */
    public UserAccount deactivate() {

        if (!active) {
            return this;
        }

        return update(name, email, roleName, false);
    }

    private static BusinessException invalidRequest(String message) {
        return new BusinessException("INVALID_REQUEST", message);
    }

    /**
     * Evita incluir credenciales en representaciones textuales.
     */
    @Override
    public String toString() {
        return "UserAccount[userId=" + userId
                + ", roleName=" + roleName
                + ", active=" + active + "]";
    }
}
