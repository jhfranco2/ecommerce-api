
package com.ecommerce.api.auth.infrastructure.adapter.output.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica la protección y comprobación
 * de contraseñas mediante BCrypt.
 */
class PasswordHashAdapterTest {

    private final PasswordHashAdapter adapter =
            new PasswordHashAdapter(
                    new BCryptPasswordEncoder(12)
            );

    @Test
    @DisplayName("Debe proteger y verificar una contraseña")
    void shouldEncodeAndVerifyPassword() {

        String password = "MiClaveEjemplo2026!";

        String hash = adapter.encode(password);

        assertThat(hash).isNotEqualTo(password);
        assertThat(hash).hasSize(60);

        assertThat(adapter.matches(password, hash))
                .isTrue();

        assertThat(adapter.matches("incorrecta", hash))
                .isFalse();
    }

    @Test
    @DisplayName("Debe generar hashes diferentes para la misma contraseña")
    void shouldGenerateDifferentHashes() {

        String password = "MiClaveEjemplo2026!";

        String first = adapter.encode(password);
        String second = adapter.encode(password);

        assertThat(first).isNotEqualTo(second);

        assertThat(adapter.matches(password, first))
                .isTrue();

        assertThat(adapter.matches(password, second))
                .isTrue();
    }
}
