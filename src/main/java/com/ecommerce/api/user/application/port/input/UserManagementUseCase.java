
package com.ecommerce.api.user.application.port.input;

import com.ecommerce.api.user.application.dto.UpdateUserCommand;
import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.application.dto.UserResult;

/**
 * Define las operaciones de consulta y administración
 * de cuentas de usuario.
 */
public interface UserManagementUseCase {

    UserResult getCurrentUser(Long userId);

    UserPage listUsers(int page, int size);

    UserResult getUser(Long userId);

    UserResult updateUser(UpdateUserCommand command);

    void deactivateUser(Long userId, Long actorId);
}
