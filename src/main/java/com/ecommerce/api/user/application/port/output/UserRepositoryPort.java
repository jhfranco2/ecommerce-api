package com.ecommerce.api.user.application.port.output;

import com.ecommerce.api.user.domain.model.UserAccount;
import com.ecommerce.api.user.domain.model.RoleName;
import java.util.Optional;

/**
 * Define las operaciones de persistencia de usuarios.
 */
public interface UserRepositoryPort {

    UserAccount save(UserAccount user);

    Optional<UserAccount> findById(Long userId);

    Optional<UserAccount> findByEmail(String email);

    boolean existsByRoleName(RoleName roleName);
}