package com.ecommerce.api.auth.application.dto;

/**
 * Representa el token de acceso generado durante
 * la autenticación del usuario.
 */
public record TokenResult(
        String accessToken,
        String tokenType,
        long expiresIn
) {

    @Override
    public String toString() {
        return "TokenResult[token protegido]";
    }
}