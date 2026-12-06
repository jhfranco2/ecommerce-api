package com.ecommerce.api.order.domain.model;

import java.math.BigDecimal;

/**
 * Representa una línea de compra con su precio histórico.
 */
public record OrderItem(
        Long orderItemId,
        Long productId,
        int quantity,
        BigDecimal unitSalePrice
) {
}