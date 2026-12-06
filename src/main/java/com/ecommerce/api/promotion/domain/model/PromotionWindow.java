
package com.ecommerce.api.promotion.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Representa un periodo comercial con descuentos parametrizables.
 */
public record PromotionWindow(
        Long promotionWindowId,
        String name,
        Instant startsAt,
        Instant endsAt,
        BigDecimal standardDiscountPct,
        BigDecimal randomDiscountPct,
        BigDecimal frequentCustomerDiscountPct
) {

    private static final BigDecimal HUNDRED =
            new BigDecimal("100");

    private static final Instant MIN_DATE =
            Instant.parse("1000-01-01T00:00:00Z");

    private static final Instant MAX_DATE =
            Instant.parse("9999-12-31T23:59:59.999999Z");

    /**
     * Valida y normaliza la configuración de la promoción.
     */
    public PromotionWindow {

        if (promotionWindowId != null && promotionWindowId <= 0) {
            throw invalidRequest(
                    "El identificador de la promoción es inválido."
            );
        }

        if (name == null || name.isBlank()
                || name.strip().length() > 120) {

            throw invalidRequest(
                    "El nombre debe contener entre 1 y 120 caracteres."
            );
        }

        name = name.strip();

        validateDate(startsAt);
        validateDate(endsAt);

        if (!endsAt.isAfter(startsAt)) {
            throw invalidRequest(
                    "La fecha de finalización debe ser posterior al inicio."
            );
        }

        standardDiscountPct = validatePercentage(
                standardDiscountPct
        );

        randomDiscountPct = validatePercentage(
                randomDiscountPct
        );

        frequentCustomerDiscountPct = validatePercentage(
                frequentCustomerDiscountPct
        );

        if (standardDiscountPct
                .add(frequentCustomerDiscountPct)
                .compareTo(HUNDRED) > 0

                || randomDiscountPct
                .add(frequentCustomerDiscountPct)
                .compareTo(HUNDRED) > 0) {

            throw invalidRequest(
                    "El descuento base más el adicional no puede superar el 100 %."
            );
        }
    }

    /**
     * Determina si la promoción aplica al instante indicado.
     * El inicio es inclusivo y el fin exclusivo.
     *
     * @param instant instante que se desea consultar
     * @return true cuando la promoción está vigente
     */
    public boolean isActiveAt(Instant instant) {

        return !instant.isBefore(startsAt)
                && instant.isBefore(endsAt);
    }

    /**
     * Valida el rango y la precisión de una fecha.
     */
    private static void validateDate(Instant value) {

        if (value == null
                || value.isBefore(MIN_DATE)
                || value.isAfter(MAX_DATE)
                || value.getNano() % 1000 != 0) {

            throw invalidRequest(
                    "La fecha es inválida o supera la precisión de microsegundos."
            );
        }
    }

    /**
     * Valida y normaliza un porcentaje de descuento.
     */
    private static BigDecimal validatePercentage(
            BigDecimal value
    ) {

        if (value == null
                || value.signum() < 0
                || value.compareTo(HUNDRED) > 0
                || value.stripTrailingZeros().scale() > 2) {

            throw invalidRequest(
                    "Los porcentajes deben estar entre 0 y 100, "
                            + "con un máximo de dos decimales."
            );
        }

        return value.setScale(
                2,
                RoundingMode.UNNECESSARY
        );
    }

    /**
     * Construye una excepción de validación de negocio.
     */
    private static BusinessException invalidRequest(
            String message
    ) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
