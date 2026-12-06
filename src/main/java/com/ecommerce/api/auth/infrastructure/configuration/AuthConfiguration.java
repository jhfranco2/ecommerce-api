
package com.ecommerce.api.auth.infrastructure.configuration;

import com.ecommerce.api.auth.application.port.input.RegisterCustomerUseCase;
import com.ecommerce.api.auth.application.port.output.PasswordHashPort;
import com.ecommerce.api.auth.application.usecase.RegisterCustomerService;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.auth.application.port.input.LoginUseCase;
import com.ecommerce.api.auth.application.port.output.TokenProviderPort;
import com.ecommerce.api.auth.application.usecase.LoginService;

import java.util.UUID;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

/**
 * Configura los componentes del módulo de autenticación.
 */
@Configuration(proxyBeanMethods = false)
public class AuthConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public RegisterCustomerUseCase registerCustomerUseCase(
            UserRepositoryPort repository,
            PasswordHashPort passwordHashPort,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager
    ) {

        RegisterCustomerService service =
                new RegisterCustomerService(
                        repository,
                        passwordHashPort,
                        auditPort,
                        Clock.systemUTC()
                );

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        return command -> transactionTemplate.execute(
                status -> service.execute(command)
        );
    }

    /**
     * Configura el caso de uso de inicio de sesión.
     */
    @Bean
    public LoginUseCase loginUseCase(
            UserRepositoryPort repository,
            PasswordHashPort passwordHashPort,
            TokenProviderPort tokenProviderPort
    ) {

        String dummyHash = passwordHashPort.encode(
                UUID.randomUUID().toString()
        );

        return new LoginService(
                repository,
                passwordHashPort,
                tokenProviderPort,
                dummyHash
        );
    }
}
