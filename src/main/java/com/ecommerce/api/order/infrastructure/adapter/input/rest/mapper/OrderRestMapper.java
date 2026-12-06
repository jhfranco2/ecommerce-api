
package com.ecommerce.api.order.infrastructure.adapter.input.rest.mapper;

import com.ecommerce.api.order.domain.model.Order;
import com.ecommerce.api.order.domain.model.OrderItem;
import com.ecommerce.api.order.domain.model.OrderSummary;

import com.ecommerce.api.order.infrastructure.adapter.input.rest.response.OrderItemResponse;
import com.ecommerce.api.order.infrastructure.adapter.input.rest.response.OrderResponse;
import com.ecommerce.api.order.infrastructure.adapter.input.rest.response.OrderSummaryResponse;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Convierte los resultados de compra en respuestas REST.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface OrderRestMapper {

    OrderSummaryResponse toResponse(OrderSummary summary);

    OrderItemResponse toResponse(OrderItem item);

    /**
     * Construye la respuesta completa sin anidar
     * los datos generales bajo una propiedad adicional.
     */
    default OrderResponse toResponse(Order order) {

        if (order == null) {
            return null;
        }

        OrderSummary summary = order.summary();

        return new OrderResponse(
                summary.orderId(),
                summary.userId(),
                summary.placedAt(),
                summary.orderType(),
                summary.promotionWindowId(),
                summary.subtotal(),
                summary.appliedBaseDiscountPct(),
                summary.appliedFrequentDiscountPct(),
                summary.discountAmount(),
                summary.total(),
                order.items().stream()
                        .map(this::toResponse)
                        .toList()
        );
    }
}
