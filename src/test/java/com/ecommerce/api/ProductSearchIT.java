
package com.ecommerce.api;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.application.port.input.ListProductsUseCase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica la búsqueda multicriterio y la paginación
 * utilizando una instancia real de MySQL.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ProductSearchIT {

    @Autowired
    private ListProductsUseCase useCase;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {

        insertProduct("IT-001", "QueryIT Cable USB", 20000, true, 10);
        insertProduct("IT-002", "QueryIT Hub USB", 50000, true, 15);
        insertProduct("IT-003", "QueryIT Mouse USB", 40000, true, 0);
        insertProduct("IT-004", "QueryIT Teclado USB", 80000, false, 20);
    }

    @Test
    @DisplayName("Debe combinar filtros sobre MySQL")
    void shouldApplyCombinedFilters() {

        ProductSearchQuery query = new ProductSearchQuery(
                null,
                "QueryIT",
                new BigDecimal("30000"),
                new BigDecimal("60000"),
                true,
                false,
                0,
                20
        );

        ProductPage result = useCase.execute(query, false);

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.items()).hasSize(1);

        assertThat(result.items().get(0).product().sku())
                .isEqualTo("IT-002");

        assertThat(result.items().get(0).availableStock())
                .isEqualTo(15);
    }

    @Test
    @DisplayName("Debe paginar los resultados y calcular el total")
    void shouldPaginateProducts() {

        ProductSearchQuery query = new ProductSearchQuery(
                null, "QueryIT", null, null,
                null, false, 1, 1
        );

        ProductPage result = useCase.execute(query, false);

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(1);
        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.items()).hasSize(1);

        assertThat(result.items().get(0).product().sku())
                .isEqualTo("IT-002");
    }

    @Test
    @DisplayName("Debe incluir productos inactivos cuando se autoriza")
    void shouldIncludeInactiveProducts() {

        ProductSearchQuery query = new ProductSearchQuery(
                null, "QueryIT", null, null,
                null, true, 0, 20
        );

        ProductPage result = useCase.execute(query, true);

        assertThat(result.totalElements()).isEqualTo(4);

        assertThat(result.items())
                .anyMatch(item -> !item.product().active());
    }

    @Test
    @DisplayName("Debe consultar por SKU exacto")
    void shouldFindProductByExactSku() {

        ProductSearchQuery query = new ProductSearchQuery(
                "IT-003", null, null, null,
                false, false, 0, 20
        );

        ProductPage result = useCase.execute(query, false);

        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).availableStock()).isZero();

        assertThat(result.items().get(0).product().sku())
                .isEqualTo("IT-003");
    }

    /**
     * Prepara productos e inventario para los escenarios
     * de integración sin utilizar datos comerciales reales.
     */
    private void insertProduct(
            String sku,
            String name,
            int price,
            boolean active,
            int stock
    ) {

        jdbcTemplate.update("""
                INSERT INTO products (
                    sku, name, current_price, active
                )
                VALUES (?, ?, ?, ?)
                """,
                sku, name, BigDecimal.valueOf(price), active
        );

        jdbcTemplate.update("""
                UPDATE inventory
                SET available_stock = ?
                WHERE product_id = (
                    SELECT product_id
                    FROM products
                    WHERE sku = ?
                )
                """,
                stock, sku
        );
    }
}
