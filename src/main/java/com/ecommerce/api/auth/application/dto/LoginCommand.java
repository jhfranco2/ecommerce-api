package com.ecommerce.api.auth.application.dto;

/**
 * Contiene las credenciales necesarias para iniciar sesión.
 */
public record LoginCommand(
        String email,
        String password
) {

    @Override
    public String toString() {
        return "LoginCommand[datos protegidos]";
    }
}