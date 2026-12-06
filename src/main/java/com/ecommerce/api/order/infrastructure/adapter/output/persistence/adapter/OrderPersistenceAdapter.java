
package com.ecommerce.api.order.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.order.application.dto.OrderPage;
import com.ecommerce.api.order.application.port.output.OrderRepositoryPort;
import com.ecommerce.api.order.domain.model.*;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

/**
 * Implementa la persistencia de órdenes mediante JDBC,
 * recuperando los importes calculados por MySQL.
 */
@Repository
@RequiredArgsConstructor
public class OrderPersistenceAdapter
        implements OrderRepositoryPort {

    private final JdbcTemplate jdbcTemplate;

    private static final String SUMMARY_COLUMNS = """
            order_id,
            user_id,
            promotion_window_id,
            placed_at,
            order_type,
            subtotal,
            applied_base_discount_pct,
            applied_frequent_discount_pct,
            discount_amount,
            total
            """;

    private static final RowMapper<OrderSummary> SUMMARY_MAPPER =
            (rs, rowNum) -> new OrderSummary(

                    rs.getLong("order_id"),

                    rs.getLong("user_id"),

                    rs.getObject(
                            "placed_at",
                            LocalDateTime.class
                    ).toInstant(ZoneOffset.UTC),

                    OrderType.valueOf(
                            rs.getString("order_type")
                    ),

                    rs.getObject(
                            "promotion_window_id",
                            Long.class
                    ),

                    rs.getBigDecimal("subtotal"),

                    rs.getBigDecimal(
                            "applied_base_discount_pct"
                    ),

                    rs.getBigDecimal(
                            "applied_frequent_discount_pct"
                    ),

                    rs.getBigDecimal("discount_amount"),

                    rs.getBigDecimal("total")
            );

    private static final RowMapper<OrderItem> ITEM_MAPPER =
            (rs, rowNum) -> new OrderItem(
                    rs.getLong("order_item_id"),
                    rs.getLong("product_id"),
                    rs.getInt("quantity"),
                    rs.getBigDecimal("unit_sale_price")
            );

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public OrderSummary insertOrder(
            Long userId,
            Long promotionWindowId,
            Instant placedAt,
            OrderType orderType,
            BigDecimal subtotal,
            BigDecimal baseDiscountPct,
            BigDecimal frequentDiscountPct
    ) {

        String sql = """
                INSERT INTO orders (
                    user_id,
                    promotion_window_id,
                    placed_at,
                    order_type,
                    subtotal,
                    applied_base_discount_pct,
                    applied_frequent_discount_pct
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            var statement = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            statement.setLong(1, userId);

            statement.setObject(
                    2,
                    promotionWindowId,
                    Types.BIGINT
            );

            statement.setObject(
                    3,
                    LocalDateTime.ofInstant(
                            placedAt,
                            ZoneOffset.UTC
                    )
            );

            statement.setString(4, orderType.name());
            statement.setBigDecimal(5, subtotal);
            statement.setBigDecimal(6, baseDiscountPct);
            statement.setBigDecimal(7, frequentDiscountPct);

            return statement;

        }, keyHolder);

        Long orderId = extractGeneratedId(keyHolder);

        return findSummary(orderId, null)
                .orElseThrow(() -> new IllegalStateException(
                        "No fue posible recuperar la orden registrada."
                ));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public OrderItem insertItem(
            Long orderId,
            Long productId,
            int quantity,
            BigDecimal unitSalePrice
    ) {

        String sql = """
                INSERT INTO order_items (
                    order_id,
                    product_id,
                    quantity,
                    unit_sale_price
                )
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            var statement = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            statement.setLong(1, orderId);
            statement.setLong(2, productId);
            statement.setInt(3, quantity);
            statement.setBigDecimal(4, unitSalePrice);

            return statement;

        }, keyHolder);

        return new OrderItem(
                extractGeneratedId(keyHolder),
                productId,
                quantity,
                unitSalePrice
        );
    }

    @Override
    @Transactional(readOnly = true)
    public long countByUserId(Long userId) {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM orders
                WHERE user_id = ?
                """,
                Long.class,
                userId
        );

        return count == null ? 0 : count;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findRandomProductIds(int limit) {

        return jdbcTemplate.queryForList(
                """
                SELECT p.product_id
                FROM products p
                INNER JOIN inventory i
                    ON i.product_id = p.product_id
                WHERE p.active = TRUE
                  AND i.available_stock > 0
                ORDER BY RAND()
                LIMIT ?
                """,
                Long.class,
                limit
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(
            Long orderId,
            Long ownerId
    ) {

        return findSummary(orderId, ownerId)
                .map(summary -> new Order(
                        summary,
                        findItems(orderId)
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderPage findPage(
            Long ownerId,
            int page,
            int size
    ) {

        long offset = (long) page * size;

        String filter = ownerId == null
                ? ""
                : " WHERE user_id = ?";

        String sql = "SELECT " + SUMMARY_COLUMNS
                + " FROM orders"
                + filter
                + """
                   ORDER BY placed_at DESC, order_id DESC
                   LIMIT ? OFFSET ?
                   """;

        List<OrderSummary> items;
        Long count;

        if (ownerId == null) {

            items = jdbcTemplate.query(
                    sql,
                    SUMMARY_MAPPER,
                    size,
                    offset
            );

            count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM orders",
                    Long.class
            );

        } else {

            items = jdbcTemplate.query(
                    sql,
                    SUMMARY_MAPPER,
                    ownerId,
                    size,
                    offset
            );

            count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM orders WHERE user_id = ?",
                    Long.class,
                    ownerId
            );
        }

        return new OrderPage(
                items,
                page,
                size,
                count == null ? 0 : count
        );
    }

    /**
     * Recupera los datos generales de una orden.
     */
    private Optional<OrderSummary> findSummary(
            Long orderId,
            Long ownerId
    ) {

        String sql = "SELECT " + SUMMARY_COLUMNS
                + " FROM orders WHERE order_id = ?";

        List<OrderSummary> result = ownerId == null

                ? jdbcTemplate.query(
                sql,
                SUMMARY_MAPPER,
                orderId
        )

                : jdbcTemplate.query(
                sql + " AND user_id = ?",
                SUMMARY_MAPPER,
                orderId,
                ownerId
        );

        return result.stream().findFirst();
    }

    /**
     * Recupera el detalle histórico de una compra.
     */
    private List<OrderItem> findItems(Long orderId) {

        return jdbcTemplate.query(
                """
                SELECT
                    order_item_id,
                    product_id,
                    quantity,
                    unit_sale_price
                FROM order_items
                WHERE order_id = ?
                ORDER BY order_item_id ASC
                """,
                ITEM_MAPPER,
                orderId
        );
    }

    private Long extractGeneratedId(
            GeneratedKeyHolder keyHolder
    ) {

        Number key = keyHolder.getKey();

        if (key == null) {
            throw new IllegalStateException(
                    "No fue posible recuperar el identificador generado."
            );
        }

        return key.longValue();
    }
}
