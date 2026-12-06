
package com.ecommerce.api.user.infrastructure.adapter.output.persistence.repository;

import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.infrastructure.adapter.output.persistence.entity.UserEntity;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Gestiona la persistencia de las cuentas de usuario.
 */
public interface UserJpaRepository
        extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByEmail(String email);

    boolean existsByRoleName(RoleName roleName);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT u
            FROM UserEntity u
            WHERE u.userId = :userId
            """)
    Optional<UserEntity> findByIdForUpdate(
            @Param("userId") Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT u
            FROM UserEntity u
            WHERE u.roleName = :roleName
              AND u.active = true
            ORDER BY u.userId ASC
            """)
    List<UserEntity> lockActiveAdministrators(
            @Param("roleName") RoleName roleName
    );
}
