
package com.ecommerce.api.auth.infrastructure.configuration;

import com.ecommerce.api.auth.application.port.output.PasswordHashPort;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Permite inicializar la primera cuenta administrativa
 * mediante configuración externa y explícita.
 */
@Configuration(proxyBeanMethods = false)
public class AdminBootstrapConfiguration {

    @Bean
    @ConditionalOnProperty(
            prefix = "ecommerce.security.bootstrap",
            name = "enabled",
            havingValue = "true"
    )
    public ApplicationRunner adminBootstrap(
            UserRepositoryPort repository,
            PasswordHashPort passwordHashPort,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager,

            @Value("${ecommerce.security.bootstrap.email}")
            String email,

            @Value("${ecommerce.security.bootstrap.password}")
            String password
    ) {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        return args -> transactionTemplate.executeWithoutResult(
                status -> {

                    if (repository.existsByRoleName(RoleName.ADMIN)) {
                        return;
                    }

                    String normalizedEmail =
                            UserAccount.normalizeEmail(email);

                    if (password == null
                            || password.isBlank()
                            || password.length() < 12
                            || password.getBytes(
                            StandardCharsets.UTF_8
                    ).length > 72) {

                        throw new IllegalStateException(
                                "La contraseña inicial del administrador "
                                        + "no cumple los requisitos."
                        );
                    }

                    if (repository.findByEmail(normalizedEmail)
                            .isPresent()) {

                        throw new IllegalStateException(
                                "El correo inicial del administrador "
                                        + "ya pertenece a otra cuenta."
                        );
                    }

                    UserAccount administrator = new UserAccount(
                            null,
                            "Administrador inicial",
                            normalizedEmail,
                            passwordHashPort.encode(password),
                            RoleName.ADMIN,
                            true,
                            Instant.now()
                                    .truncatedTo(ChronoUnit.MICROS)
                    );

                    UserAccount saved =
                            repository.save(administrator);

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
                }
        );
    }
}
