
package com.ecommerce.api;

import com.ecommerce.api.order.application.dto.CreateOrderCommand;
import com.ecommerce.api.order.application.port.input.OrderUseCase;
import com.ecommerce.api.order.domain.model.Order;
import com.ecommerce.api.order.domain.model.OrderType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Verifica la persistencia integral de una orden
 * y la atomicidad entre operaciones JDBC y JPA.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OrderFlowIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OrderUseCase orderUseCase;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    @DisplayName("Debe persistir y revertir integralmente las operaciones de compra")
    void shouldPersistAndRollbackOrder() {

        String suffix = UUID.randomUUID().toString();

        String email = "order-" + suffix + "@example.test";
        String sku = "IT-" + suffix;

        jdbcTemplate.update(
                """
                INSERT INTO users (
                    name,
                    email,
                    password_hash,
                    role_name,
                    active
                )
                VALUES (?, ?, ?, 'CUSTOMER', TRUE)
                """,
                "Cliente integración",
                email,
                "hash-exclusivo-pruebas"
        );

        Long userId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE email = ?",
                Long.class,
                email
        );

        jdbcTemplate.update(
                """
                INSERT INTO products (
                    sku,
                    name,
                    current_price,
                    active
                )
                VALUES (?, ?, ?, TRUE)
                """,
                sku,
                "Producto integración",
                new BigDecimal("50000.00")
        );

        Long productId = jdbcTemplate.queryForObject(
                "SELECT product_id FROM products WHERE sku = ?",
                Long.class,
                sku
        );

        jdbcTemplate.update(
                """
                UPDATE inventory
                SET available_stock = 5
                WHERE product_id = ?
                """,
                productId
        );

        jdbcTemplate.update(
                """
                INSERT INTO inventory_movements (
                    product_id,
                    user_id,
                    movement_type,
                    quantity_change,
                    reason
                )
                VALUES (?, ?, 'RECEIPT', 5, 'Preparación de prueba')
                """,
                productId,
                userId
        );

        CreateOrderCommand command = new CreateOrderCommand(
                userId,
                OrderType.STANDARD,
                List.of(
                        new CreateOrderCommand.Item(productId, 2)
                )
        );

        Order saved = orderUseCase.createOrder(command);

        assertThat(saved.summary().orderId()).isPositive();

        assertThat(saved.summary().subtotal())
                .isEqualByComparingTo("100000.00");

        assertThat(saved.summary().total())
                .isEqualByComparingTo(
                        saved.summary().subtotal().subtract(
                                saved.summary().discountAmount()
                        )
                );

        assertThat(saved.items()).hasSize(1);

        assertThat(readStock(productId)).isEqualTo(3);
        assertThat(countOrders(userId)).isEqualTo(1L);
        assertThat(countSales(productId)).isEqualTo(1L);
        assertThat(countOrderAuditEvents(userId)).isEqualTo(1L);

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );

        // Se registra una segunda compra y se fuerza
        // una reversión de la transacción completa.
        assertThatThrownBy(() ->
                transaction.executeWithoutResult(status -> {

                    orderUseCase.createOrder(command);

                    throw new IllegalStateException(
                            "Fallo controlado para verificar rollback."
                    );
                })
        ).isInstanceOf(IllegalStateException.class)
                .hasMessage(
                        "Fallo controlado para verificar rollback."
                );

        assertThat(readStock(productId)).isEqualTo(3);
        assertThat(countOrders(userId)).isEqualTo(1L);
        assertThat(countSales(productId)).isEqualTo(1L);
        assertThat(countOrderAuditEvents(userId)).isEqualTo(1L);
    }

    private Integer readStock(Long productId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT available_stock
                FROM inventory
                WHERE product_id = ?
                """,
                Integer.class,
                productId
        );
    }

    private Long countOrders(Long userId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM orders
                WHERE user_id = ?
                """,
                Long.class,
                userId
        );
    }

    private Long countSales(Long productId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM inventory_movements
                WHERE product_id = ?
                  AND movement_type = 'SALE'
                """,
                Long.class,
                productId
        );
    }

    private Long countOrderAuditEvents(Long userId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_events
                WHERE user_id = ?
                  AND entity_name = 'orders'
                  AND action_name = 'CREATE'
                """,
                Long.class,
                userId
        );
    }
}
