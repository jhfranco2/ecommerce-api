package com.ecommerce.api.auth.application.dto;

/**
 * Contiene los datos necesarios para registrar
 * una cuenta de cliente.
 */
public record RegisterCustomerCommand(
        String name,
        String email,
        String password
) {

    @Override
    public String toString() {
        return "RegisterCustomerCommand[datos protegidos]";
    }
}