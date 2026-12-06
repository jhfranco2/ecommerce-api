
package com.ecommerce.api.user.application.port.output;

import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;

import java.util.List;
import java.util.Optional;

/**
 * Define las operaciones de persistencia de usuarios.
 */
public interface UserRepositoryPort {

    UserAccount save(UserAccount user);

    Optional<UserAccount> findById(Long userId);

    Optional<UserAccount> findByEmail(String email);

    boolean existsByRoleName(RoleName roleName);

    UserPage findPage(int page, int size);

    Optional<UserAccount> findByIdForUpdate(Long userId);

    /**
     * Bloquea las cuentas administrativas activas
     * durante una operación de administración.
     */
    List<UserAccount> lockActiveAdministrators();
}
