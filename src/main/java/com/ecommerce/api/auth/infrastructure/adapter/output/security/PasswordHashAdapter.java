package com.ecommerce.api.auth.infrastructure.adapter.output.security;

import com.ecommerce.api.auth.application.port.output.PasswordHashPort;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Implementa la protección de contraseñas mediante
 * el codificador configurado en Spring Security.
 */
@Component
@RequiredArgsConstructor
public class PasswordHashAdapter implements PasswordHashPort {

    private final PasswordEncoder passwordEncoder;

    @Override
    public String encode(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    @Override
    public boolean matches(
            String rawPassword,
            String passwordHash
    ) {
        return passwordEncoder.matches(rawPassword, passwordHash);
    }
}