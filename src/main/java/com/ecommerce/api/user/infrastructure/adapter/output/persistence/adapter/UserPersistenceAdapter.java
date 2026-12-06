
package com.ecommerce.api.user.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;
import com.ecommerce.api.user.infrastructure.adapter.output.persistence.mapper.UserPersistenceMapper;
import com.ecommerce.api.user.infrastructure.adapter.output.persistence.repository.UserJpaRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Implementa las operaciones de persistencia de usuarios.
 */
@Repository
@RequiredArgsConstructor
public class UserPersistenceAdapter implements UserRepositoryPort {

    private final UserJpaRepository repository;
    private final UserPersistenceMapper mapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public UserAccount save(UserAccount user) {

        try {

            return mapper.toDomain(
                    repository.saveAndFlush(
                            mapper.toEntity(user)
                    )
            );

        } catch (DataIntegrityViolationException exception) {

            Throwable cause = exception;

            while (cause != null) {

                if (cause instanceof SQLException sqlException
                        && sqlException.getErrorCode() == 1062) {

                    throw new ConflictException(
                            "El correo electrónico ya está registrado."
                    );
                }

                cause = cause.getCause();
            }

            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findById(Long userId) {

        return repository.findById(userId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findByEmail(String email) {

        return repository.findByEmail(email)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByRoleName(RoleName roleName) {

        return repository.existsByRoleName(roleName);
    }
}
