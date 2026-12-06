
package com.ecommerce.api.auth.application.usecase;

import com.ecommerce.api.auth.application.dto.LoginCommand;
import com.ecommerce.api.auth.application.dto.TokenResult;
import com.ecommerce.api.auth.application.port.input.LoginUseCase;
import com.ecommerce.api.auth.application.port.output.PasswordHashPort;
import com.ecommerce.api.auth.application.port.output.TokenProviderPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.UnauthorizedException;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.UserAccount;

import java.nio.charset.StandardCharsets;

/**
 * Implementa la autenticación de usuarios mediante
 * la comprobación de sus credenciales y estado.
 */
public class LoginService implements LoginUseCase {

    private final UserRepositoryPort repository;
    private final PasswordHashPort passwordHashPort;
    private final TokenProviderPort tokenProviderPort;
    private final String dummyPasswordHash;

    public LoginService(
            UserRepositoryPort repository,
            PasswordHashPort passwordHashPort,
            TokenProviderPort tokenProviderPort,
            String dummyPasswordHash
    ) {
        this.repository = repository;
        this.passwordHashPort = passwordHashPort;
        this.tokenProviderPort = tokenProviderPort;
        this.dummyPasswordHash = dummyPasswordHash;
    }

    @Override
    public TokenResult execute(LoginCommand command) {

        if (command == null
                || command.password() == null
                || command.password().isEmpty()
                || command.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BusinessException(
                    "INVALID_REQUEST",
                    "Las credenciales proporcionadas son inválidas."
            );
        }

        String email = UserAccount.normalizeEmail(
                command.email()
        );

        UserAccount user = repository.findByEmail(email)
                .orElse(null);

        String passwordHash = user == null
                ? dummyPasswordHash
                : user.passwordHash();

        boolean validPassword = passwordHashPort.matches(
                command.password(),
                passwordHash
        );

        if (user == null || !validPassword || !user.active()) {

            throw new UnauthorizedException(
                    "Correo electrónico o contraseña incorrectos."
            );
        }

        return tokenProviderPort.generate(user);
    }
}
