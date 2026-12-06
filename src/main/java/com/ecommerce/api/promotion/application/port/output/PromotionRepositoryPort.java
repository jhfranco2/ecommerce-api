package com.ecommerce.api.promotion.application.port.output;

import com.ecommerce.api.promotion.application.dto.PromotionPage;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;

import java.time.Instant;
import java.util.Optional;

/**
 * Define las operaciones de persistencia y consulta
 * de ventanas promocionales.
 */
public interface PromotionRepositoryPort {

    void lockWrites();

    PromotionWindow save(PromotionWindow promotion);

    Optional<PromotionWindow> findById(Long promotionWindowId);

    PromotionPage findPage(int page, int size);

    boolean existsOverlapping(
            Instant startsAt,
            Instant endsAt,
            Long excludedId
    );

    Optional<PromotionWindow> findActiveAt(Instant instant);
}