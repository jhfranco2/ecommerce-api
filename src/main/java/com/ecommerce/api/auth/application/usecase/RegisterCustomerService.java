
package com.ecommerce.api.auth.application.usecase;

import com.ecommerce.api.auth.application.dto.RegisterCustomerCommand;
import com.ecommerce.api.auth.application.port.input.RegisterCustomerUseCase;
import com.ecommerce.api.auth.application.port.output.PasswordHashPort;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.UserAccount;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Implementa el registro de cuentas de cliente,
 * garantizando la unicidad del correo y la protección
 * de las credenciales.
 */
public class RegisterCustomerService
        implements RegisterCustomerUseCase {

    private final UserRepositoryPort repository;
    private final PasswordHashPort passwordHashPort;
    private final AuditPort auditPort;
    private final Clock clock;

    public RegisterCustomerService(
            UserRepositoryPort repository,
            PasswordHashPort passwordHashPort,
            AuditPort auditPort,
            Clock clock
    ) {
        this.repository = repository;
        this.passwordHashPort = passwordHashPort;
        this.auditPort = auditPort;
        this.clock = clock;
    }

    @Override
    public UserResult execute(RegisterCustomerCommand command) {

        if (command == null) {
            throw invalidRequest(
                    "Los datos de registro son obligatorios."
            );
        }

        validatePassword(command.password());

        String email = UserAccount.normalizeEmail(
                command.email()
        );

        if (repository.findByEmail(email).isPresent()) {

            throw new ConflictException(
                    "El correo electrónico ya está registrado."
            );
        }

        String passwordHash = passwordHashPort.encode(
                command.password()
        );

        UserAccount user = UserAccount.createCustomer(
                command.name(),
                email,
                passwordHash,
                clock.instant().truncatedTo(ChronoUnit.MICROS)
        );

        UserAccount saved = repository.save(user);

        auditPort.record(
                saved.userId(),
                "CREATE",
                "users",
                saved.userId(),
                null,
                Map.of(
                        "name", saved.name(),
                        "email", saved.email(),
                        "roleName", saved.roleName().name(),
                        "active", saved.active()
                )
        );

        return new UserResult(
                saved.userId(),
                saved.name(),
                saved.email(),
                saved.roleName(),
                saved.active(),
                saved.createdAt()
        );
    }

    /**
     * Valida la longitud de la contraseña y evita
     * superar el límite de entrada de BCrypt.
     */
    private void validatePassword(String password) {

        if (password == null
                || password.isBlank()
                || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw invalidRequest(
                    "La contraseña debe contener al menos 12 caracteres "
                            + "y no superar los 72 bytes en UTF-8."
            );
        }
    }

    private BusinessException invalidRequest(String message) {
        return new BusinessException("INVALID_REQUEST", message);
    }
}
