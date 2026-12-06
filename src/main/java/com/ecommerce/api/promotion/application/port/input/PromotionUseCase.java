package com.ecommerce.api.promotion.application.port.input;

import com.ecommerce.api.promotion.application.dto.PromotionCommand;
import com.ecommerce.api.promotion.application.dto.PromotionPage;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;

/**
 * Define las operaciones administrativas de promociones.
 */
public interface PromotionUseCase {

    PromotionPage listPromotions(int page, int size);

    PromotionWindow getPromotion(Long promotionWindowId);

    PromotionWindow createPromotion(PromotionCommand command);

    PromotionWindow replacePromotion(
            Long promotionWindowId,
            PromotionCommand command
    );
}