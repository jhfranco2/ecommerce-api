
package com.ecommerce.api.promotion.application.usecase;

import com.ecommerce.api.promotion.application.dto.PromotionCommand;
import com.ecommerce.api.promotion.application.dto.PromotionPage;
import com.ecommerce.api.promotion.application.port.input.PromotionUseCase;
import com.ecommerce.api.promotion.application.port.output.PromotionRepositoryPort;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;

import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

import java.util.Map;

/**
 * Implementa las operaciones de administración
 * de ventanas promocionales.
 */
public class PromotionService implements PromotionUseCase {

    private final PromotionRepositoryPort repository;
    private final AuditPort auditPort;

    public PromotionService(
            PromotionRepositoryPort repository,
            AuditPort auditPort
    ) {
        this.repository = repository;
        this.auditPort = auditPort;
    }

    @Override
    public PromotionPage listPromotions(int page, int size) {

        if (page < 0 || size < 1 || size > 100
                || (long) page * size > Integer.MAX_VALUE) {

            throw invalidRequest(
                    "Los parámetros de paginación son inválidos."
            );
        }

        return repository.findPage(page, size);
    }

    @Override
    public PromotionWindow getPromotion(Long promotionWindowId) {

        validateIdentifier(promotionWindowId);

        return repository.findById(promotionWindowId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "La ventana promocional no está disponible."
                ));
    }

    @Override
    public PromotionWindow createPromotion(
            PromotionCommand command
    ) {

        PromotionWindow candidate = buildPromotion(
                null,
                command
        );

        repository.lockWrites();

        validateOverlap(candidate);

        PromotionWindow saved = repository.save(candidate);

        auditPort.record(
                command.actorId(),
                "CREATE",
                "promotion_windows",
                saved.promotionWindowId(),
                null,
                buildAuditData(saved)
        );

        return saved;
    }

    @Override
    public PromotionWindow replacePromotion(
            Long promotionWindowId,
            PromotionCommand command
    ) {

        validateIdentifier(promotionWindowId);

        PromotionWindow candidate = buildPromotion(
                promotionWindowId,
                command
        );

        repository.lockWrites();

        PromotionWindow current = getPromotion(
                promotionWindowId
        );

        validateOverlap(candidate);

        if (current.equals(candidate)) {
            return current;
        }

        PromotionWindow saved = repository.save(candidate);

        auditPort.record(
                command.actorId(),
                "UPDATE",
                "promotion_windows",
                saved.promotionWindowId(),
                buildAuditData(current),
                buildAuditData(saved)
        );

        return saved;
    }

    private PromotionWindow buildPromotion(
            Long promotionWindowId,
            PromotionCommand command
    ) {

        if (command == null) {
            throw invalidRequest(
                    "La configuración de la promoción es obligatoria."
            );
        }

        validateIdentifier(command.actorId());

        return new PromotionWindow(
                promotionWindowId,
                command.name(),
                command.startsAt(),
                command.endsAt(),
                command.standardDiscountPct(),
                command.randomDiscountPct(),
                command.frequentCustomerDiscountPct()
        );
    }

    /**
     * Verifica que el periodo no coincida parcialmente
     * con otra ventana promocional.
     */
    private void validateOverlap(PromotionWindow candidate) {

        if (repository.existsOverlapping(
                candidate.startsAt(),
                candidate.endsAt(),
                candidate.promotionWindowId()
        )) {

            throw new ConflictException(
                    "El periodo coincide con otra ventana promocional."
            );
        }
    }

    private void validateIdentifier(Long identifier) {

        if (identifier == null || identifier <= 0) {
            throw invalidRequest(
                    "El identificador debe ser mayor que cero."
            );
        }
    }

    private Map<String, Object> buildAuditData(
            PromotionWindow promotion
    ) {

        return Map.of(
                "name", promotion.name(),
                "startsAt", promotion.startsAt().toString(),
                "endsAt", promotion.endsAt().toString(),
                "standardDiscountPct",
                promotion.standardDiscountPct(),
                "randomDiscountPct",
                promotion.randomDiscountPct(),
                "frequentCustomerDiscountPct",
                promotion.frequentCustomerDiscountPct()
        );
    }

    private BusinessException invalidRequest(String message) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
