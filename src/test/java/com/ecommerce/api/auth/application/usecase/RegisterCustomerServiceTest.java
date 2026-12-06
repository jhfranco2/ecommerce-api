
package com.ecommerce.api.auth.application.usecase;

import com.ecommerce.api.auth.application.dto.RegisterCustomerCommand;
import com.ecommerce.api.auth.application.port.output.PasswordHashPort;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Verifica las reglas de registro de clientes
 * y la protección de sus credenciales.
 */
@ExtendWith(MockitoExtension.class)
class RegisterCustomerServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-12-06T17:00:00Z");

    private static final String PASSWORD =
            "MiClaveEjemplo2026!";

    private static final String HASH =
            "hash-simulado";

    @Mock
    private UserRepositoryPort repository;

    @Mock
    private PasswordHashPort passwordHashPort;

    @Mock
    private AuditPort auditPort;

    private RegisterCustomerService service;

    @BeforeEach
    void setUp() {

        service = new RegisterCustomerService(
                repository,
                passwordHashPort,
                auditPort,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    @DisplayName("Debe registrar un cliente con contraseña protegida")
    void shouldRegisterCustomer() {

        RegisterCustomerCommand command =
                new RegisterCustomerCommand(
                        "María Pérez",
                        "MARIA@example.test",
                        PASSWORD
                );

        UserAccount saved = buildUser();

        when(repository.findByEmail("maria@example.test"))
                .thenReturn(Optional.empty());

        when(passwordHashPort.encode(PASSWORD))
                .thenReturn(HASH);

        when(repository.save(any(UserAccount.class)))
                .thenReturn(saved);

        UserResult result = service.execute(command);

        assertThat(result.userId()).isEqualTo(1L);
        assertThat(result.name()).isEqualTo("María Pérez");
        assertThat(result.email()).isEqualTo("maria@example.test");
        assertThat(result.roleName()).isEqualTo(RoleName.CUSTOMER);
        assertThat(result.active()).isTrue();
        assertThat(result.createdAt()).isEqualTo(NOW);

        verify(repository).save(argThat(user ->
                user.userId() == null
                        && HASH.equals(user.passwordHash())
                        && user.roleName() == RoleName.CUSTOMER
                        && user.active()
        ));

        verify(auditPort).record(
                eq(1L),
                eq("CREATE"),
                eq("users"),
                eq(1L),
                isNull(),
                argThat(data ->
                        !data.containsKey("password")
                                && !data.containsKey("passwordHash")
                                && "CUSTOMER".equals(data.get("roleName"))
                )
        );
    }

    @Test
    @DisplayName("Debe rechazar un correo electrónico duplicado")
    void shouldRejectDuplicateEmail() {

        when(repository.findByEmail("maria@example.test"))
                .thenReturn(Optional.of(buildUser()));

        RegisterCustomerCommand command =
                new RegisterCustomerCommand(
                        "María Pérez",
                        "maria@example.test",
                        PASSWORD
                );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(ConflictException.class)
                .hasMessage(
                        "El correo electrónico ya está registrado."
                );

        verify(repository, never()).save(any());
        verifyNoInteractions(passwordHashPort, auditPort);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"12345678", "            "})
    @DisplayName("Debe rechazar contraseñas inválidas")
    void shouldRejectInvalidPassword(String password) {

        RegisterCustomerCommand command =
                new RegisterCustomerCommand(
                        "María Pérez",
                        "maria@example.test",
                        password
                );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(
                repository,
                passwordHashPort,
                auditPort
        );
    }

    @Test
    @DisplayName("Debe rechazar contraseñas superiores al límite de BCrypt")
    void shouldRejectOversizedPassword() {

        RegisterCustomerCommand command =
                new RegisterCustomerCommand(
                        "María Pérez",
                        "maria@example.test",
                        "á".repeat(37)
                );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(
                repository,
                passwordHashPort,
                auditPort
        );
    }

    @Test
    @DisplayName("Debe rechazar un correo electrónico inválido")
    void shouldRejectInvalidEmail() {

        RegisterCustomerCommand command =
                new RegisterCustomerCommand(
                        "María Pérez",
                        "correo-invalido",
                        PASSWORD
                );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(
                repository,
                passwordHashPort,
                auditPort
        );
    }

    @Test
    @DisplayName("Debe rechazar un comando de registro nulo")
    void shouldRejectNullCommand() {

        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(
                repository,
                passwordHashPort,
                auditPort
        );
    }

    @Test
    @DisplayName("No debe registrar auditoría si falla la persistencia")
    void shouldNotAuditWhenPersistenceFails() {

        RegisterCustomerCommand command =
                new RegisterCustomerCommand(
                        "María Pérez",
                        "maria@example.test",
                        PASSWORD
                );

        when(repository.findByEmail("maria@example.test"))
                .thenReturn(Optional.empty());

        when(passwordHashPort.encode(PASSWORD))
                .thenReturn(HASH);

        when(repository.save(any(UserAccount.class)))
                .thenThrow(new ConflictException(
                        "El correo electrónico ya está registrado."
                ));

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(ConflictException.class);

        verifyNoInteractions(auditPort);
    }

    /**
     * Construye una cuenta persistida para las pruebas.
     */
    private UserAccount buildUser() {

        return new UserAccount(
                1L,
                "María Pérez",
                "maria@example.test",
                HASH,
                RoleName.CUSTOMER,
                true,
                NOW
        );
    }
}
