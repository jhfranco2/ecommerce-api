
package com.ecommerce.api.order.application.port.output;

import com.ecommerce.api.order.application.dto.OrderPage;
import com.ecommerce.api.order.domain.model.Order;
import com.ecommerce.api.order.domain.model.OrderItem;
import com.ecommerce.api.order.domain.model.OrderSummary;
import com.ecommerce.api.order.domain.model.OrderType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Define las operaciones de persistencia y consulta de órdenes.
 */
public interface OrderRepositoryPort {

    OrderSummary insertOrder(
            Long userId,
            Long promotionWindowId,
            Instant placedAt,
            OrderType orderType,
            BigDecimal subtotal,
            BigDecimal baseDiscountPct,
            BigDecimal frequentDiscountPct
    );

    OrderItem insertItem(
            Long orderId,
            Long productId,
            int quantity,
            BigDecimal unitSalePrice
    );

    long countByUserId(Long userId);

    List<Long> findRandomProductIds(int limit);

    /**
     * Consulta una orden restringida al comprador indicado.
     * Un propietario nulo permite la consulta administrativa.
     */
    Optional<Order> findById(Long orderId, Long ownerId);

    OrderPage findPage(Long ownerId, int page, int size);
}
