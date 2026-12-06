
package com.ecommerce.api.promotion.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;

/**
 * Verifica las restricciones temporales y comerciales
 * de las ventanas promocionales.
 */
class PromotionWindowTest {

    private static final Instant START =
            Instant.parse("2026-12-01T05:00:00Z");

    private static final Instant END =
            Instant.parse("2027-01-01T05:00:00Z");

    @Test
    @DisplayName("Debe construir una promoción válida")
    void shouldCreatePromotion() {

        PromotionWindow promotion = build(
                START, END, "10", "50", "5"
        );

        assertThat(promotion.name()).isEqualTo("Diciembre");

        assertThat(promotion.standardDiscountPct())
                .isEqualTo(new BigDecimal("10.00"));

        assertThat(promotion.randomDiscountPct())
                .isEqualTo(new BigDecimal("50.00"));
    }

    @Test
    @DisplayName("Debe incluir el inicio y excluir el fin")
    void shouldValidateTimeBoundaries() {

        PromotionWindow promotion = build(
                START, END, "10", "50", "5"
        );

        assertThat(promotion.isActiveAt(
                START.minusSeconds(1)
        )).isFalse();

        assertThat(promotion.isActiveAt(START))
                .isTrue();

        assertThat(promotion.isActiveAt(
                END.minusNanos(1000)
        )).isTrue();

        assertThat(promotion.isActiveAt(END))
                .isFalse();
    }

    @Test
    @DisplayName("Debe rechazar un periodo con fechas iguales")
    void shouldRejectEqualDates() {

        assertThatThrownBy(() ->
                build(START, START, "10", "50", "5")
        ).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Debe rechazar una fecha final anterior al inicio")
    void shouldRejectInvalidDateRange() {

        assertThatThrownBy(() ->
                build(END, START, "10", "50", "5")
        ).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Debe rechazar fechas con precisión no soportada")
    void shouldRejectUnsupportedPrecision() {

        assertThatThrownBy(() ->
                build(
                        START.plusNanos(1),
                        END,
                        "10", "50", "5"
                )
        ).isInstanceOf(BusinessException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "-1,50,5",
            "10,101,5",
            "10,50,-5",
            "10.123,50,5",
            "96,50,5",
            "10,96,5"
    })
    @DisplayName("Debe rechazar porcentajes inválidos")
    void shouldRejectInvalidPercentages(
            String standard,
            String random,
            String frequent
    ) {

        assertThatThrownBy(() ->
                build(
                        START, END,
                        standard, random, frequent
                )
        ).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Debe permitir un descuento acumulado del 100 por ciento")
    void shouldAllowMaximumDiscount() {

        PromotionWindow promotion = build(
                START, END, "95", "95", "5"
        );

        assertThat(
                promotion.randomDiscountPct().add(
                        promotion.frequentCustomerDiscountPct()
                )
        ).isEqualByComparingTo("100");
    }

    private PromotionWindow build(
            Instant startsAt,
            Instant endsAt,
            String standard,
            String random,
            String frequent
    ) {

        return new PromotionWindow(
                null,
                "Diciembre",
                startsAt,
                endsAt,
                new BigDecimal(standard),
                new BigDecimal(random),
                new BigDecimal(frequent)
        );
    }
}
