
package com.ecommerce.api.user.infrastructure.configuration;

import com.ecommerce.api.shared.application.port.output.AuditPort;

import com.ecommerce.api.user.application.dto.UpdateUserCommand;
import com.ecommerce.api.user.application.dto.UserPage;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.application.port.input.UserManagementUseCase;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.application.usecase.UserManagementService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Configura los casos de uso y límites transaccionales
 * del módulo de usuarios.
 */
@Configuration(proxyBeanMethods = false)
public class UserConfiguration {

    @Bean
    public UserManagementUseCase userManagementUseCase(
            UserRepositoryPort repository,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager
    ) {

        UserManagementService service =
                new UserManagementService(repository, auditPort);

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        return new UserManagementUseCase() {

            @Override
            public UserResult getCurrentUser(Long userId) {

                return service.getCurrentUser(userId);
            }

            @Override
            public UserPage listUsers(int page, int size) {

                return service.listUsers(page, size);
            }

            @Override
            public UserResult getUser(Long userId) {

                return service.getUser(userId);
            }

            @Override
            public UserResult updateUser(
                    UpdateUserCommand command
            ) {

                return transactionTemplate.execute(
                        status -> service.updateUser(command)
                );
            }

            @Override
            public void deactivateUser(
                    Long userId,
                    Long actorId
            ) {

                transactionTemplate.executeWithoutResult(
                        status -> service.deactivateUser(
                                userId,
                                actorId
                        )
                );
            }
        };
    }
}
