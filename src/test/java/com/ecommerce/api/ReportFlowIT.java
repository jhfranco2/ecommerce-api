
package com.ecommerce.api;

import com.ecommerce.api.report.application.port.input.ReportUseCase;
import com.ecommerce.api.report.application.dto.CustomerFrequency;
import com.ecommerce.api.report.application.dto.ProductSales;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
@Transactional
class ReportFlowIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ReportUseCase reportUseCase;

    @Test
    @DisplayName("Debe calcular los rankings sobre el historial de compras")
    void shouldCalculateReports() {

        Long firstUser = createUser("report-first@example.test");
        Long secondUser = createUser("report-second@example.test");

        Long firstProduct = createProduct("REPORT-001");
        Long secondProduct = createProduct("REPORT-002");

        createOrder(firstUser, firstProduct, 3);
        createOrder(firstUser, secondProduct, 2);
        createOrder(secondUser, firstProduct, 4);

        assertThat(reportUseCase.topSellingProducts())
                .extracting(
                        ProductSales::productId,
                        ProductSales::unitsSold
                )
                .containsExactly(
                        tuple(firstProduct, 7L),
                        tuple(secondProduct, 2L)
                );

        assertThat(reportUseCase.frequentCustomers())
                .extracting(
                        CustomerFrequency::userId,
                        CustomerFrequency::orderCount
                )
                .containsExactly(
                        tuple(firstUser, 2L),
                        tuple(secondUser, 1L)
                );
    }

    private Long createUser(String email) {

        jdbcTemplate.update("""
                INSERT INTO users (
                    name,
                    email,
                    password_hash,
                    role_name,
                    active
                )
                VALUES (?, ?, ?, 'CUSTOMER', TRUE)
                """,
                "Cliente de prueba",
                email,
                "hash-simulado"
        );

        return jdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE email = ?",
                Long.class,
                email
        );
    }

    private Long createProduct(String sku) {

        jdbcTemplate.update("""
                INSERT INTO products (
                    sku, name, current_price, active
                )
                VALUES (?, ?, 10000, TRUE)
                """,
                sku,
                "Producto " + sku
        );

        return jdbcTemplate.queryForObject(
                "SELECT product_id FROM products WHERE sku = ?",
                Long.class,
                sku
        );
    }

    private void createOrder(
            Long userId,
            Long productId,
            int quantity
    ) {

        jdbcTemplate.update("""
                INSERT INTO orders (
                    user_id,
                    order_type,
                    subtotal
                )
                VALUES (?, 'STANDARD', ?)
                """,
                userId,
                quantity * 10000L
        );

        Long orderId = jdbcTemplate.queryForObject(
                """
                SELECT MAX(order_id)
                FROM orders
                WHERE user_id = ?
                """,
                Long.class,
                userId
        );

        jdbcTemplate.update("""
                INSERT INTO order_items (
                    order_id,
                    product_id,
                    quantity,
                    unit_sale_price
                )
                VALUES (?, ?, ?, 10000)
                """,
                orderId,
                productId,
                quantity
        );
    }
}
