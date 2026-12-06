package com.ecommerce.api.promotion.application.dto;

import com.ecommerce.api.promotion.domain.model.PromotionWindow;

import java.util.List;

/**
 * Representa una consulta paginada de promociones.
 */
public record PromotionPage(
        List<PromotionWindow> items,
        int page,
        int size,
        long totalElements
) {

    public PromotionPage {
        items = List.copyOf(items);
    }
}