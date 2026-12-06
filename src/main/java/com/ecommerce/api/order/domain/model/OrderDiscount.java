
package com.ecommerce.api.order.domain.model;

import com.ecommerce.api.promotion.domain.model.PromotionWindow;

import java.math.BigDecimal;

/**
 * Representa los descuentos aplicables a una orden.
 */
public record OrderDiscount(
        Long promotionWindowId,
        BigDecimal baseDiscountPct,
        BigDecimal frequentDiscountPct
) {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    /**
     * Determina los porcentajes aplicables según la modalidad
     * de compra y la condición de cliente frecuente.
     */
    public static OrderDiscount calculate(
            PromotionWindow promotion,
            OrderType orderType,
            boolean frequentCustomer
    ) {

        if (promotion == null) {

            return new OrderDiscount(
                    null,
                    ZERO,
                    ZERO
            );
        }

        BigDecimal baseDiscount = switch (orderType) {

            case STANDARD -> promotion.standardDiscountPct();

            case RANDOM -> promotion.randomDiscountPct();
        };

        BigDecimal additionalDiscount = frequentCustomer
                ? promotion.frequentCustomerDiscountPct()
                : ZERO;

        return new OrderDiscount(
                promotion.promotionWindowId(),
                baseDiscount,
                additionalDiscount
        );
    }
}
