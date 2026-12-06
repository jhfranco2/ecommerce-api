
package com.ecommerce.api.order.infrastructure.configuration;

import com.ecommerce.api.inventory.application.port.output.InventoryRepositoryPort;

import com.ecommerce.api.order.application.dto.CreateOrderCommand;
import com.ecommerce.api.order.application.dto.OrderPage;
import com.ecommerce.api.order.application.port.input.OrderUseCase;
import com.ecommerce.api.order.application.port.output.OrderRepositoryPort;
import com.ecommerce.api.order.application.usecase.OrderService;
import com.ecommerce.api.order.domain.model.Order;

import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.promotion.application.port.output.PromotionRepositoryPort;
import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.shared.application.port.output.AuditPort;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

/**
 * Configura los casos de uso y límites transaccionales
 * del módulo de pedidos.
 */
@Configuration(proxyBeanMethods = false)
public class OrderConfiguration {

    @Bean
    public OrderUseCase orderUseCase(
            OrderRepositoryPort orderRepository,
            ProductRepositoryPort productRepository,
            InventoryRepositoryPort inventoryRepository,
            PromotionRepositoryPort promotionRepository,
            UserRepositoryPort userRepository,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager,

            @Value("${ecommerce.orders.frequent-customer-threshold:3}")
            int threshold
    ) {

        OrderService service = new OrderService(
                orderRepository,
                productRepository,
                inventoryRepository,
                promotionRepository,
                userRepository,
                auditPort,
                Clock.systemUTC(),
                threshold
        );

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );

        return new OrderUseCase() {

            @Override
            public Order createOrder(
                    CreateOrderCommand command
            ) {

                return transactionTemplate.execute(
                        status -> service.createOrder(command)
                );
            }

            @Override
            public OrderPage listOrders(
                    Long userId,
                    boolean administrator,
                    int page,
                    int size
            ) {

                return service.listOrders(
                        userId,
                        administrator,
                        page,
                        size
                );
            }

            @Override
            public Order getOrder(
                    Long orderId,
                    Long userId,
                    boolean administrator
            ) {

                return service.getOrder(
                        orderId,
                        userId,
                        administrator
                );
            }
        };
    }
}
