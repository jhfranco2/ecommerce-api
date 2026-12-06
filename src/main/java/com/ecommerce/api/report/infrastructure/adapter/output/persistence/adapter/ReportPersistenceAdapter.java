
package com.ecommerce.api.report.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.report.application.dto.CustomerFrequency;
import com.ecommerce.api.report.application.dto.ProductSales;
import com.ecommerce.api.report.application.port.output.ReportRepositoryPort;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementa las consultas estadísticas mediante
 * agregaciones sobre el historial de compras.
 */
@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportPersistenceAdapter
        implements ReportRepositoryPort {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public List<ProductSales> findTopSellingProducts() {

        String sql = """
                SELECT
                    p.product_id,
                    p.sku,
                    p.name,
                    SUM(i.quantity) AS units_sold
                FROM order_items i
                INNER JOIN products p
                    ON p.product_id = i.product_id
                GROUP BY
                    p.product_id,
                    p.sku,
                    p.name
                ORDER BY
                    units_sold DESC,
                    p.product_id ASC
                LIMIT 5
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ProductSales(
                        rs.getLong("product_id"),
                        rs.getString("sku"),
                        rs.getString("name"),
                        rs.getLong("units_sold")
                )
        );
    }

    @Override
    public List<CustomerFrequency> findFrequentCustomers() {

        String sql = """
                SELECT
                    u.user_id,
                    u.name,
                    COUNT(*) AS order_count
                FROM orders o
                INNER JOIN users u
                    ON u.user_id = o.user_id
                GROUP BY
                    u.user_id,
                    u.name
                ORDER BY
                    order_count DESC,
                    u.user_id ASC
                LIMIT 5
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new CustomerFrequency(
                        rs.getLong("user_id"),
                        rs.getString("name"),
                        rs.getLong("order_count")
                )
        );
    }
}
