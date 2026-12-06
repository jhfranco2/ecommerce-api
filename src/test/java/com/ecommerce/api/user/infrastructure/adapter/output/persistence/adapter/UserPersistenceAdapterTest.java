
package com.ecommerce.api.user.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.shared.domain.exception.ConflictException;

import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;
import com.ecommerce.api.user.infrastructure.adapter.output.persistence.entity.UserEntity;
import com.ecommerce.api.user.infrastructure.adapter.output.persistence.mapper.UserPersistenceMapper;
import com.ecommerce.api.user.infrastructure.adapter.output.persistence.repository.UserJpaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mapstruct.factory.Mappers;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserPersistenceAdapterTest {

    @Mock
    private UserJpaRepository repository;

    private UserPersistenceAdapter adapter;

    private UserPersistenceMapper mapper;

    @BeforeEach
    void setUp() {

        mapper = Mappers.getMapper(
                UserPersistenceMapper.class
        );

        adapter = new UserPersistenceAdapter(
                repository,
                mapper
        );
    }

    @Test
    @DisplayName("Debe persistir una cuenta y convertir el resultado")
    void shouldSaveUser() {

        UserAccount user = UserAccount.createCustomer(
                "María Pérez",
                "maria@example.test",
                "hash-simulado",
                Instant.parse("2026-12-06T17:00:00Z")
        );

        when(repository.saveAndFlush(any(UserEntity.class)))
                .thenReturn(buildEntity());

        UserAccount saved = adapter.save(user);

        assertThat(saved.userId()).isEqualTo(2L);

        assertThat(saved.passwordHash())
                .isEqualTo("hash-simulado");

        assertThat(saved.createdAt())
                .isEqualTo(user.createdAt());

        verify(repository).saveAndFlush(argThat(entity ->
                entity.getUserId() == null
                        && entity.getRoleName() == RoleName.CUSTOMER
                        && entity.getEmail().equals(user.email())
        ));
    }

    @Test
    @DisplayName("Debe consultar una cuenta por identificador")
    void shouldFindById() {

        when(repository.findById(2L))
                .thenReturn(Optional.of(buildEntity()));

        assertThat(adapter.findById(2L))
                .isPresent()
                .get()
                .extracting(UserAccount::userId)
                .isEqualTo(2L);
    }

    @Test
    @DisplayName("Debe consultar una cuenta por correo")
    void shouldFindByEmail() {

        when(repository.findByEmail("maria@example.test"))
                .thenReturn(Optional.of(buildEntity()));

        assertThat(adapter.findByEmail("maria@example.test"))
                .isPresent();
    }

    @Test
    @DisplayName("Debe retornar vacío cuando no existe una cuenta")
    void shouldReturnEmptyWhenMissing() {

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        assertThat(adapter.findById(99L)).isEmpty();
    }

    @Test
    @DisplayName("Debe verificar la existencia de administradores")
    void shouldCheckAdministratorExistence() {

        when(repository.existsByRoleName(RoleName.ADMIN))
                .thenReturn(true);

        assertThat(adapter.existsByRoleName(RoleName.ADMIN))
                .isTrue();
    }

    @Test
    @DisplayName("Debe consultar usuarios de forma paginada")
    void shouldFindPage() {

        PageRequest pageable = PageRequest.of(
                0,
                20,
                Sort.by("userId").ascending()
        );

        when(repository.findAll(pageable))
                .thenReturn(new PageImpl<>(
                        List.of(buildEntity()),
                        pageable,
                        1
                ));

        UserPage result = adapter.findPage(0, 20);

        assertThat(result.items()).hasSize(1);
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(1);

        assertThat(result.items().get(0).email())
                .isEqualTo("maria@example.test");
    }

    @Test
    @DisplayName("Debe consultar una cuenta para actualización")
    void shouldFindByIdForUpdate() {

        when(repository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(buildEntity()));

        assertThat(adapter.findByIdForUpdate(2L))
                .isPresent();
    }

    @Test
    @DisplayName("Debe consultar las cuentas administrativas activas")
    void shouldLockActiveAdministrators() {

        UserEntity administrator = new UserEntity(
                1L,
                "Administrador",
                "admin@example.test",
                "hash-simulado",
                RoleName.ADMIN,
                true,
                LocalDateTime.parse("2026-12-06T17:00:00")
        );

        when(repository.lockActiveAdministrators(RoleName.ADMIN))
                .thenReturn(List.of(administrator));

        assertThat(adapter.lockActiveAdministrators())
                .hasSize(1)
                .allMatch(user -> user.roleName() == RoleName.ADMIN);
    }

    @Test
    @DisplayName("Debe traducir el error de correo duplicado")
    void shouldTranslateDuplicateEmail() {

        UserAccount user = mapper.toDomain(buildEntity());

        SQLException sqlException = new SQLException(
                "Duplicate entry",
                "23000",
                1062
        );

        when(repository.saveAndFlush(any(UserEntity.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Restricción de unicidad",
                        sqlException
                ));

        assertThatThrownBy(() -> adapter.save(user))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Debe propagar errores de persistencia no reconocidos")
    void shouldPropagateOtherPersistenceErrors() {

        UserAccount user = mapper.toDomain(buildEntity());

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Error de persistencia"
                );

        when(repository.saveAndFlush(any(UserEntity.class)))
                .thenThrow(exception);

        assertThatThrownBy(() -> adapter.save(user))
                .isSameAs(exception);
    }

    private UserEntity buildEntity() {

        return new UserEntity(
                2L,
                "María Pérez",
                "maria@example.test",
                "hash-simulado",
                RoleName.CUSTOMER,
                true,
                LocalDateTime.parse("2026-12-06T17:00:00")
        );
    }
}
