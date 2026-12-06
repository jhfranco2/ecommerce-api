
package com.ecommerce.api.inventory.infrastructure.configuration;

import com.ecommerce.api.inventory.application.dto.CreateMovementCommand;
import com.ecommerce.api.inventory.application.dto.MovementPage;
import com.ecommerce.api.inventory.application.port.input.InventoryUseCase;
import com.ecommerce.api.inventory.application.port.output.InventoryRepositoryPort;
import com.ecommerce.api.inventory.application.usecase.InventoryService;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;

import com.ecommerce.api.shared.application.port.output.AuditPort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

/**
 * Configura los casos de uso y límites transaccionales
 * del módulo de inventario.
 */
@Configuration(proxyBeanMethods = false)
public class InventoryConfiguration {

    @Bean
    public InventoryUseCase inventoryUseCase(
            InventoryRepositoryPort repository,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager
    ) {

        InventoryService service = new InventoryService(
                repository,
                auditPort,
                Clock.systemUTC()
        );

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        return new InventoryUseCase() {

            @Override
            public Inventory getInventory(Long productId) {

                return service.getInventory(productId);
            }

            @Override
            public MovementPage listMovements(
                    Long productId,
                    int page,
                    int size
            ) {

                return service.listMovements(
                        productId,
                        page,
                        size
                );
            }

            @Override
            public InventoryMovement createMovement(
                    CreateMovementCommand command
            ) {

                return transactionTemplate.execute(
                        status -> service.createMovement(command)
                );
            }
        };
    }
}
