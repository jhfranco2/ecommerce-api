
package com.ecommerce.api.auth.application.usecase;

import com.ecommerce.api.auth.application.dto.LoginCommand;
import com.ecommerce.api.auth.application.dto.TokenResult;
import com.ecommerce.api.auth.application.port.output.PasswordHashPort;
import com.ecommerce.api.auth.application.port.output.TokenProviderPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.UnauthorizedException;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    private static final String EMAIL = "maria@example.test";
    private static final String PASSWORD = "MiClaveEjemplo2026!";
    private static final String HASH = "hash-simulado";
    private static final String DUMMY_HASH = "hash-auxiliar";

    @Mock
    private UserRepositoryPort repository;

    @Mock
    private PasswordHashPort passwordHashPort;

    @Mock
    private TokenProviderPort tokenProviderPort;

    private LoginService service;

    @BeforeEach
    void setUp() {

        service = new LoginService(
                repository,
                passwordHashPort,
                tokenProviderPort,
                DUMMY_HASH
        );
    }

    @Test
    @DisplayName("Debe generar un token para credenciales válidas")
    void shouldAuthenticateUser() {

        UserAccount user = buildUser(true);

        TokenResult expected = new TokenResult(
                "token-simulado",
                "Bearer",
                3600
        );

        when(repository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordHashPort.matches(PASSWORD, HASH))
                .thenReturn(true);

        when(tokenProviderPort.generate(user))
                .thenReturn(expected);

        TokenResult result = service.execute(
                new LoginCommand(EMAIL, PASSWORD)
        );

        assertThat(result).isEqualTo(expected);

        verify(tokenProviderPort).generate(user);
    }

    @Test
    @DisplayName("Debe rechazar una contraseña incorrecta")
    void shouldRejectInvalidPassword() {

        when(repository.findByEmail(EMAIL))
                .thenReturn(Optional.of(buildUser(true)));

        when(passwordHashPort.matches(PASSWORD, HASH))
                .thenReturn(false);

        assertThatThrownBy(() -> service.execute(
                new LoginCommand(EMAIL, PASSWORD)
        )).isInstanceOf(UnauthorizedException.class);

        verifyNoInteractions(tokenProviderPort);
    }

    @Test
    @DisplayName("Debe rechazar una cuenta inexistente")
    void shouldRejectMissingAccount() {

        when(repository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        when(passwordHashPort.matches(PASSWORD, DUMMY_HASH))
                .thenReturn(false);

        assertThatThrownBy(() -> service.execute(
                new LoginCommand(EMAIL, PASSWORD)
        )).isInstanceOf(UnauthorizedException.class);

        verify(passwordHashPort)
                .matches(PASSWORD, DUMMY_HASH);

        verifyNoInteractions(tokenProviderPort);
    }

    @Test
    @DisplayName("Debe rechazar una cuenta inactiva")
    void shouldRejectInactiveAccount() {

        when(repository.findByEmail(EMAIL))
                .thenReturn(Optional.of(buildUser(false)));

        when(passwordHashPort.matches(PASSWORD, HASH))
                .thenReturn(true);

        assertThatThrownBy(() -> service.execute(
                new LoginCommand(EMAIL, PASSWORD)
        )).isInstanceOf(UnauthorizedException.class);

        verifyNoInteractions(tokenProviderPort);
    }

    @Test
    @DisplayName("Debe rechazar un comando nulo")
    void shouldRejectNullCommand() {

        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(
                repository,
                passwordHashPort,
                tokenProviderPort
        );
    }

    @Test
    @DisplayName("Debe rechazar contraseñas superiores a 72 bytes")
    void shouldRejectOversizedPassword() {

        assertThatThrownBy(() -> service.execute(
                new LoginCommand(EMAIL, "á".repeat(37))
        )).isInstanceOf(BusinessException.class);

        verifyNoInteractions(
                repository,
                passwordHashPort,
                tokenProviderPort
        );
    }

    private UserAccount buildUser(boolean active) {

        return new UserAccount(
                1L,
                "María Pérez",
                EMAIL,
                HASH,
                RoleName.CUSTOMER,
                active,
                Instant.parse("2026-12-06T17:00:00Z")
        );
    }
}
