
package com.ecommerce.api.user.application.usecase;

import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;
import com.ecommerce.api.shared.domain.exception.UnauthorizedException;

import com.ecommerce.api.user.application.dto.UpdateUserCommand;
import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Verifica las reglas de administración de usuarios,
 * protección de administradores y auditoría.
 */
@ExtendWith(MockitoExtension.class)
class UserManagementServiceTest {

    @Mock
    private UserRepositoryPort repository;

    @Mock
    private AuditPort auditPort;

    @InjectMocks
    private UserManagementService service;

    @Test
    @DisplayName("Debe consultar el perfil de una cuenta activa")
    void shouldGetCurrentUser() {

        UserAccount user = customer();

        when(repository.findById(2L))
                .thenReturn(Optional.of(user));

        assertThat(service.getCurrentUser(2L))
                .isEqualTo(UserResult.from(user));
    }

    @Test
    @DisplayName("Debe rechazar la consulta de perfil de una cuenta inactiva")
    void shouldRejectInactiveProfile() {

        when(repository.findById(2L))
                .thenReturn(Optional.of(customer().deactivate()));

        assertThatThrownBy(() -> service.getCurrentUser(2L))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("Debe consultar una cuenta inactiva desde administración")
    void shouldGetInactiveUser() {

        UserAccount inactive = customer().deactivate();

        when(repository.findById(2L))
                .thenReturn(Optional.of(inactive));

        assertThat(service.getUser(2L).active())
                .isFalse();
    }

    @Test
    @DisplayName("Debe retornar una página de usuarios")
    void shouldListUsers() {

        UserPage expected = new UserPage(
                List.of(UserResult.from(customer())),
                0,
                20,
                1
        );

        when(repository.findPage(0, 20))
                .thenReturn(expected);

        assertThat(service.listUsers(0, 20))
                .isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "-1,20",
            "0,0",
            "0,101",
            "2147483647,100"
    })
    @DisplayName("Debe rechazar parámetros de paginación inválidos")
    void shouldRejectInvalidPagination(
            int page,
            int size
    ) {

        assertThatThrownBy(() -> service.listUsers(page, size))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Debe rechazar la consulta de una cuenta inexistente")
    void shouldRejectMissingUser() {

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUser(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Debe actualizar únicamente el nombre enviado")
    void shouldUpdateUserName() {

        UserAccount current = customer();

        UserAccount updated = current.update(
                "Nombre actualizado",
                current.email(),
                current.roleName(),
                true
        );

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(administrator()));

        when(repository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(current));

        when(repository.save(updated))
                .thenReturn(updated);

        UserResult result = service.updateUser(
                new UpdateUserCommand(
                        2L,
                        "Nombre actualizado",
                        null,
                        null,
                        null,
                        1L
                )
        );

        assertThat(result.name())
                .isEqualTo("Nombre actualizado");

        assertThat(result.email()).isEqualTo(current.email());

        verify(repository).save(argThat(user ->
                user.passwordHash().equals(current.passwordHash())
        ));

        verify(auditPort).record(
                eq(1L),
                eq("UPDATE"),
                eq("users"),
                eq(2L),
                argThat(data -> current.name().equals(data.get("name"))),
                argThat(data ->
                        "Nombre actualizado".equals(data.get("name"))
                                && !data.containsKey("passwordHash")
                )
        );
    }

    @Test
    @DisplayName("Debe actualizar y normalizar el correo electrónico")
    void shouldUpdateEmail() {

        UserAccount current = customer();

        UserAccount updated = current.update(
                current.name(),
                "nuevo@example.test",
                current.roleName(),
                true
        );

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(administrator()));

        when(repository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(current));

        when(repository.findByEmail("nuevo@example.test"))
                .thenReturn(Optional.empty());

        when(repository.save(updated))
                .thenReturn(updated);

        UserResult result = service.updateUser(
                new UpdateUserCommand(
                        2L, null, "NUEVO@example.test",
                        null, null, 1L
                )
        );

        assertThat(result.email())
                .isEqualTo("nuevo@example.test");
    }

    @Test
    @DisplayName("Debe rechazar un correo perteneciente a otra cuenta")
    void shouldRejectDuplicatedEmail() {

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(administrator()));

        when(repository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(customer()));

        when(repository.findByEmail("admin@example.test"))
                .thenReturn(Optional.of(administrator()));

        assertThatThrownBy(() -> service.updateUser(
                new UpdateUserCommand(
                        2L, null, "admin@example.test",
                        null, null, 1L
                )
        )).isInstanceOf(ConflictException.class);

        verify(repository, never()).save(any());
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe impedir cambiar el rol del último administrador")
    void shouldProtectLastAdministratorRole() {

        UserAccount admin = administrator();

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(admin));

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.updateUser(
                new UpdateUserCommand(
                        1L, null, null,
                        RoleName.CUSTOMER, null, 1L
                )
        )).isInstanceOf(ConflictException.class);

        verify(repository, never()).save(any());
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe impedir desactivar el último administrador")
    void shouldProtectLastAdministrator() {

        UserAccount admin = administrator();

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(admin));

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(admin));

        assertThatThrownBy(() ->
                service.deactivateUser(1L, 1L)
        ).isInstanceOf(ConflictException.class);

        verify(repository, never()).save(any());
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe desactivar una cuenta de cliente")
    void shouldDeactivateCustomer() {

        UserAccount current = customer();
        UserAccount deactivated = current.deactivate();

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(administrator()));

        when(repository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(current));

        when(repository.save(deactivated))
                .thenReturn(deactivated);

        service.deactivateUser(2L, 1L);

        verify(repository).save(deactivated);

        verify(auditPort).record(
                eq(1L),
                eq("DEACTIVATE"),
                eq("users"),
                eq(2L),
                argThat(data ->
                        Boolean.TRUE.equals(data.get("active"))
                ),
                argThat(data ->
                        Boolean.FALSE.equals(data.get("active"))
                )
        );
    }

    @Test
    @DisplayName("Debe permitir desactivar un administrador si existe otro")
    void shouldDeactivateAdministratorWhenAnotherExists() {

        UserAccount current = administrator();

        UserAccount other = new UserAccount(
                3L,
                "Segundo administrador",
                "admin2@example.test",
                "hash-simulado",
                RoleName.ADMIN,
                true,
                current.createdAt()
        );

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(current, other));

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(current));

        when(repository.save(current.deactivate()))
                .thenReturn(current.deactivate());

        service.deactivateUser(1L, 3L);

        verify(repository).save(current.deactivate());
    }

    @Test
    @DisplayName("Debe permitir desactivar nuevamente una cuenta inactiva")
    void shouldAllowRepeatedDeactivation() {

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(administrator()));

        when(repository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(customer().deactivate()));

        service.deactivateUser(2L, 1L);

        verify(repository, never()).save(any());
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe reactivar una cuenta desactivada")
    void shouldReactivateUser() {

        UserAccount active = customer();
        UserAccount inactive = active.deactivate();

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(administrator()));

        when(repository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(inactive));

        when(repository.save(active))
                .thenReturn(active);

        UserResult result = service.updateUser(
                new UpdateUserCommand(
                        2L, null, null,
                        null, true, 1L
                )
        );

        assertThat(result.active()).isTrue();
    }

    @Test
    @DisplayName("Debe evitar escrituras cuando no existen cambios")
    void shouldAvoidUnnecessaryUpdates() {

        UserAccount user = customer();

        when(repository.lockActiveAdministrators())
                .thenReturn(List.of(administrator()));

        when(repository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(user));

        service.updateUser(
                new UpdateUserCommand(
                        2L, user.name(), null,
                        null, null, 1L
                )
        );

        verify(repository, never()).save(any());
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe rechazar una actualización vacía")
    void shouldRejectEmptyUpdate() {

        assertThatThrownBy(() -> service.updateUser(
                new UpdateUserCommand(
                        2L, null, null, null, null, 1L
                )
        )).isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    @Test
    @DisplayName("Debe rechazar un identificador inválido")
    void shouldRejectInvalidIdentifier() {

        assertThatThrownBy(() -> service.getUser(0L))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Debe rechazar un comando nulo")
    void shouldRejectNullCommand() {

        assertThatThrownBy(() -> service.updateUser(null))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    private UserAccount customer() {

        return new UserAccount(
                2L,
                "María Pérez",
                "maria@example.test",
                "hash-simulado",
                RoleName.CUSTOMER,
                true,
                Instant.parse("2026-12-06T17:00:00Z")
        );
    }

    private UserAccount administrator() {

        return new UserAccount(
                1L,
                "Administrador",
                "admin@example.test",
                "hash-administrador",
                RoleName.ADMIN,
                true,
                Instant.parse("2026-12-06T17:00:00Z")
        );
    }
}
