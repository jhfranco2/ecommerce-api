package com.ecommerce.api.order.application.port.input;

import com.ecommerce.api.order.application.dto.CreateOrderCommand;
import com.ecommerce.api.order.application.dto.OrderPage;
import com.ecommerce.api.order.domain.model.Order;

/**
 * Define las operaciones de registro y consulta de compras.
 */
public interface OrderUseCase {

    Order createOrder(CreateOrderCommand command);

    OrderPage listOrders(
            Long userId,
            boolean administrator,
            int page,
            int size
    );

    Order getOrder(
            Long orderId,
            Long userId,
            boolean administrator
    );
}