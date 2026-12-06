
package com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.promotion.domain.model.PromotionWindow;
import com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.entity.PromotionEntity;
import com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.mapper.PromotionPersistenceMapper;
import com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.repository.PromotionJpaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mapstruct.factory.Mappers;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PromotionPersistenceAdapterTest {

    private static final Instant START =
            Instant.parse("2026-12-01T05:00:00Z");

    private static final Instant END =
            Instant.parse("2027-01-01T05:00:00Z");

    @Mock
    private PromotionJpaRepository repository;

    private PromotionPersistenceAdapter adapter;

    private PromotionPersistenceMapper mapper;

    @BeforeEach
    void setUp() {

        mapper = Mappers.getMapper(
                PromotionPersistenceMapper.class
        );

        adapter = new PromotionPersistenceAdapter(
                repository,
                mapper
        );
    }

    @Test
    @DisplayName("Debe adquirir el bloqueo de escritura")
    void shouldLockWrites() {

        when(repository.lockWrites())
                .thenReturn(Optional.of(1));

        adapter.lockWrites();

        verify(repository).lockWrites();
    }

    @Test
    @DisplayName("Debe rechazar la ausencia del registro de sincronización")
    void shouldRejectMissingLock() {

        when(repository.lockWrites())
                .thenReturn(Optional.empty());

        assertThatThrownBy(adapter::lockWrites)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Debe persistir y mapear una promoción")
    void shouldSavePromotion() {

        PromotionWindow promotion = mapper.toDomain(
                entity(null)
        );

        when(repository.saveAndFlush(any(PromotionEntity.class)))
                .thenReturn(entity(1L));

        PromotionWindow saved = adapter.save(promotion);

        assertThat(saved.promotionWindowId())
                .isEqualTo(1L);

        assertThat(saved.startsAt()).isEqualTo(START);
        assertThat(saved.endsAt()).isEqualTo(END);

        verify(repository).saveAndFlush(argThat(value ->
                value.getPromotionWindowId() == null
                        && value.getStartsAt().equals(
                        LocalDateTime.parse(
                                "2026-12-01T05:00:00"
                        )
                )
        ));
    }

    @Test
    @DisplayName("Debe consultar una promoción existente")
    void shouldFindPromotion() {

        when(repository.findById(1L))
                .thenReturn(Optional.of(entity(1L)));

        assertThat(adapter.findById(1L))
                .isPresent();
    }

    @Test
    @DisplayName("Debe consultar las promociones ordenadas")
    void shouldFindPage() {

        PageRequest pageable = PageRequest.of(
                0,
                20,
                Sort.by(
                        Sort.Direction.DESC,
                        "startsAt",
                        "promotionWindowId"
                )
        );

        when(repository.findAll(pageable))
                .thenReturn(new PageImpl<>(
                        List.of(entity(1L)),
                        pageable,
                        1
                ));

        var result = adapter.findPage(0, 20);

        assertThat(result.items()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.page()).isZero();
    }

    @Test
    @DisplayName("Debe detectar periodos superpuestos")
    void shouldDetectOverlap() {

        when(repository.countOverlapping(
                mapper.toLocalDateTime(START),
                mapper.toLocalDateTime(END),
                null
        )).thenReturn(1L);

        assertThat(adapter.existsOverlapping(
                START, END, null
        )).isTrue();
    }

    @Test
    @DisplayName("Debe permitir periodos sin superposiciones")
    void shouldAllowNonOverlappingPeriod() {

        when(repository.countOverlapping(
                mapper.toLocalDateTime(START),
                mapper.toLocalDateTime(END),
                1L
        )).thenReturn(0L);

        assertThat(adapter.existsOverlapping(
                START, END, 1L
        )).isFalse();
    }

    @Test
    @DisplayName("Debe encontrar la promoción vigente")
    void shouldFindActivePromotion() {

        when(repository.findActiveAt(
                mapper.toLocalDateTime(START)
        )).thenReturn(Optional.of(entity(1L)));

        assertThat(adapter.findActiveAt(START))
                .isPresent();
    }

    @Test
    @DisplayName("Debe retornar vacío cuando no existe una promoción vigente")
    void shouldReturnEmptyActivePromotion() {

        when(repository.findActiveAt(
                mapper.toLocalDateTime(END)
        )).thenReturn(Optional.empty());

        assertThat(adapter.findActiveAt(END))
                .isEmpty();
    }

    private PromotionEntity entity(Long id) {

        return new PromotionEntity(
                id,
                "Diciembre",
                LocalDateTime.parse("2026-12-01T05:00:00"),
                LocalDateTime.parse("2027-01-01T05:00:00"),
                new BigDecimal("10"),
                new BigDecimal("50"),
                new BigDecimal("5")
        );
    }
}
