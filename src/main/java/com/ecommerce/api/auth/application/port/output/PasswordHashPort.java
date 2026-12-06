package com.ecommerce.api.auth.application.port.output;

/**
 * Define las operaciones de protección y verificación
 * de contraseñas de usuario.
 */
public interface PasswordHashPort {

    String encode(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}