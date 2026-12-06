
package com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.promotion.application.dto.PromotionPage;
import com.ecommerce.api.promotion.application.port.output.PromotionRepositoryPort;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;
import com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.mapper.PromotionPersistenceMapper;
import com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.repository.PromotionJpaRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Implementa las operaciones de persistencia
 * y consulta de ventanas promocionales.
 */
@Repository
@RequiredArgsConstructor
public class PromotionPersistenceAdapter
        implements PromotionRepositoryPort {

    private final PromotionJpaRepository repository;
    private final PromotionPersistenceMapper mapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockWrites() {

        repository.lockWrites()
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el registro de sincronización de promociones."
                ));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public PromotionWindow save(PromotionWindow promotion) {

        return mapper.toDomain(
                repository.saveAndFlush(
                        mapper.toEntity(promotion)
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PromotionWindow> findById(
            Long promotionWindowId
    ) {

        return repository.findById(promotionWindowId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PromotionPage findPage(int page, int size) {

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Direction.DESC,
                        "startsAt",
                        "promotionWindowId"
                )
        );

        var result = repository.findAll(pageable);

        return new PromotionPage(
                result.getContent()
                        .stream()
                        .map(mapper::toDomain)
                        .toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements()
        );
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean existsOverlapping(
            Instant startsAt,
            Instant endsAt,
            Long excludedId
    ) {

        return repository.countOverlapping(
                mapper.toLocalDateTime(startsAt),
                mapper.toLocalDateTime(endsAt),
                excludedId
        ) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PromotionWindow> findActiveAt(
            Instant instant
    ) {

        return repository.findActiveAt(
                mapper.toLocalDateTime(instant)
        ).map(mapper::toDomain);
    }
}
