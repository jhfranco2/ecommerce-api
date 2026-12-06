
package com.ecommerce.api.user.application.usecase;

import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;
import com.ecommerce.api.shared.domain.exception.UnauthorizedException;

import com.ecommerce.api.user.application.dto.UpdateUserCommand;
import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.application.port.input.UserManagementUseCase;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;

import java.util.List;
import java.util.Map;

/**
 * Implementa las operaciones de consulta y administración
 * de cuentas de usuario.
 */
public class UserManagementService implements UserManagementUseCase {

    private final UserRepositoryPort repository;
    private final AuditPort auditPort;

    public UserManagementService(
            UserRepositoryPort repository,
            AuditPort auditPort
    ) {
        this.repository = repository;
        this.auditPort = auditPort;
    }

    @Override
    public UserResult getCurrentUser(Long userId) {

        validateIdentifier(userId);

        return repository.findById(userId)
                .filter(UserAccount::active)
                .map(UserResult::from)
                .orElseThrow(() -> new UnauthorizedException(
                        "La cuenta no está disponible."
                ));
    }

    @Override
    public UserPage listUsers(int page, int size) {

        if (page < 0 || size < 1 || size > 100
                || (long) page * size > Integer.MAX_VALUE) {

            throw invalidRequest(
                    "Los parámetros de paginación son inválidos."
            );
        }

        return repository.findPage(page, size);
    }

    @Override
    public UserResult getUser(Long userId) {

        validateIdentifier(userId);

        return repository.findById(userId)
                .map(UserResult::from)
                .orElseThrow(this::userNotFound);
    }

    @Override
    public UserResult updateUser(UpdateUserCommand command) {

        if (command == null) {
            throw invalidRequest(
                    "Los datos de actualización son obligatorios."
            );
        }

        validateIdentifier(command.userId());
        validateIdentifier(command.actorId());

        if (command.name() == null
                && command.email() == null
                && command.roleName() == null
                && command.active() == null) {

            throw invalidRequest(
                    "Debe proporcionar al menos un campo para actualizar."
            );
        }

        List<UserAccount> administrators =
                repository.lockActiveAdministrators();

        UserAccount current = findForUpdate(command.userId());

        UserAccount updated = current.update(

                command.name() != null
                        ? command.name()
                        : current.name(),

                command.email() != null
                        ? command.email()
                        : current.email(),

                command.roleName() != null
                        ? command.roleName()
                        : current.roleName(),

                command.active() != null
                        ? command.active()
                        : current.active()
        );

        validateAdministratorAvailability(
                current,
                updated,
                administrators
        );

        if (!current.email().equals(updated.email())) {

            repository.findByEmail(updated.email())
                    .filter(user ->
                            !user.userId().equals(current.userId())
                    )
                    .ifPresent(user -> {
                        throw new ConflictException(
                                "El correo electrónico ya está registrado."
                        );
                    });
        }

        if (current.equals(updated)) {
            return UserResult.from(current);
        }

        UserAccount saved = repository.save(updated);

        recordAudit(
                command.actorId(),
                "UPDATE",
                current,
                saved
        );

        return UserResult.from(saved);
    }

    @Override
    public void deactivateUser(Long userId, Long actorId) {

        validateIdentifier(userId);
        validateIdentifier(actorId);

        List<UserAccount> administrators =
                repository.lockActiveAdministrators();

        UserAccount current = findForUpdate(userId);

        if (!current.active()) {
            return;
        }

        UserAccount deactivated = current.deactivate();

        validateAdministratorAvailability(
                current,
                deactivated,
                administrators
        );

        UserAccount saved = repository.save(deactivated);

        recordAudit(
                actorId,
                "DEACTIVATE",
                current,
                saved
        );
    }

    /**
     * Impide retirar el rol administrativo o desactivar
     * la última cuenta administrativa activa.
     */
    private void validateAdministratorAvailability(
            UserAccount current,
            UserAccount updated,
            List<UserAccount> administrators
    ) {

        boolean wasActiveAdministrator =
                current.active()
                        && current.roleName() == RoleName.ADMIN;

        boolean remainsActiveAdministrator =
                updated.active()
                        && updated.roleName() == RoleName.ADMIN;

        if (wasActiveAdministrator
                && !remainsActiveAdministrator) {

            boolean anotherAdministratorExists =
                    administrators.stream()
                            .anyMatch(user ->
                                    !user.userId()
                                            .equals(current.userId())
                            );

            if (!anotherAdministratorExists) {

                throw new ConflictException(
                        "Debe permanecer al menos un administrador activo."
                );
            }
        }
    }

    private UserAccount findForUpdate(Long userId) {

        return repository.findByIdForUpdate(userId)
                .orElseThrow(this::userNotFound);
    }

    private void validateIdentifier(Long userId) {

        if (userId == null || userId <= 0) {

            throw invalidRequest(
                    "El identificador del usuario debe ser mayor que cero."
            );
        }
    }

    /**
     * Registra el estado anterior y posterior de la cuenta
     * sin exponer información de autenticación.
     */
    private void recordAudit(
            Long actorId,
            String action,
            UserAccount previous,
            UserAccount current
    ) {

        auditPort.record(
                actorId,
                action,
                "users",
                current.userId(),
                buildAuditData(previous),
                buildAuditData(current)
        );
    }

    private Map<String, Object> buildAuditData(
            UserAccount user
    ) {

        return Map.of(
                "name", user.name(),
                "email", user.email(),
                "roleName", user.roleName().name(),
                "active", user.active()
        );
    }

    private ResourceNotFoundException userNotFound() {

        return new ResourceNotFoundException(
                "El usuario no está disponible."
        );
    }

    private BusinessException invalidRequest(String message) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
