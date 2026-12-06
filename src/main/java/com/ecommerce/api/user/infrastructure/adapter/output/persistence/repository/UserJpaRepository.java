package com.ecommerce.api.user.infrastructure.adapter.output.persistence.repository;

import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.infrastructure.adapter.output.persistence.entity.UserEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Gestiona la persistencia de las cuentas de usuario.
 */
public interface UserJpaRepository
        extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByEmail(String email);

    boolean existsByRoleName(RoleName roleName);
}