
package com.ecommerce.api.promotion.application.usecase;

import com.ecommerce.api.promotion.application.dto.PromotionCommand;
import com.ecommerce.api.promotion.application.dto.PromotionPage;
import com.ecommerce.api.promotion.application.port.output.PromotionRepositoryPort;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;

import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Verifica las operaciones administrativas
 * y la prevención de superposiciones.
 */
@ExtendWith(MockitoExtension.class)
class PromotionServiceTest {

    private static final Instant START =
            Instant.parse("2026-12-01T05:00:00Z");

    private static final Instant END =
            Instant.parse("2027-01-01T05:00:00Z");

    @Mock
    private PromotionRepositoryPort repository;

    @Mock
    private AuditPort auditPort;

    @InjectMocks
    private PromotionService service;

    @Test
    @DisplayName("Debe crear una promoción y registrar auditoría")
    void shouldCreatePromotion() {

        PromotionWindow saved = promotion(1L, "Diciembre");

        when(repository.existsOverlapping(
                START, END, null
        )).thenReturn(false);

        when(repository.save(any(PromotionWindow.class)))
                .thenReturn(saved);

        assertThat(service.createPromotion(command("Diciembre")))
                .isEqualTo(saved);

        var ordered = inOrder(repository, auditPort);

        ordered.verify(repository).lockWrites();

        ordered.verify(repository).existsOverlapping(
                START, END, null
        );

        ordered.verify(repository).save(
                promotion(null, "Diciembre")
        );

        ordered.verify(auditPort).record(
                eq(5L),
                eq("CREATE"),
                eq("promotion_windows"),
                eq(1L),
                isNull(),
                argThat(data ->
                        "Diciembre".equals(data.get("name"))
                )
        );
    }

    @Test
    @DisplayName("Debe rechazar una promoción superpuesta")
    void shouldRejectOverlappingPromotion() {

        when(repository.existsOverlapping(
                START, END, null
        )).thenReturn(true);

        assertThatThrownBy(() ->
                service.createPromotion(command("Diciembre"))
        ).isInstanceOf(ConflictException.class);

        verify(repository, never()).save(any());
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe consultar una promoción por identificador")
    void shouldGetPromotion() {

        PromotionWindow expected = promotion(1L, "Diciembre");

        when(repository.findById(1L))
                .thenReturn(Optional.of(expected));

        assertThat(service.getPromotion(1L))
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("Debe rechazar una promoción inexistente")
    void shouldRejectMissingPromotion() {

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPromotion(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Debe consultar promociones de forma paginada")
    void shouldListPromotions() {

        PromotionPage expected = new PromotionPage(
                List.of(promotion(1L, "Diciembre")),
                0, 20, 1
        );

        when(repository.findPage(0, 20))
                .thenReturn(expected);

        assertThat(service.listPromotions(0, 20))
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("Debe reemplazar una promoción excluyendo su identificador")
    void shouldReplacePromotion() {

        PromotionWindow current = promotion(1L, "Diciembre");

        PromotionWindow updated = promotion(
                1L,
                "Promoción navideña"
        );

        when(repository.findById(1L))
                .thenReturn(Optional.of(current));

        when(repository.existsOverlapping(
                START, END, 1L
        )).thenReturn(false);

        when(repository.save(updated))
                .thenReturn(updated);

        assertThat(service.replacePromotion(
                1L,
                command("Promoción navideña")
        )).isEqualTo(updated);

        verify(repository).lockWrites();

        verify(repository).existsOverlapping(
                START, END, 1L
        );

        verify(auditPort).record(
                eq(5L),
                eq("UPDATE"),
                eq("promotion_windows"),
                eq(1L),
                argThat(data ->
                        "Diciembre".equals(data.get("name"))
                ),
                argThat(data ->
                        "Promoción navideña".equals(data.get("name"))
                )
        );
    }

    @Test
    @DisplayName("Debe rechazar una superposición durante el reemplazo")
    void shouldRejectOverlappingReplacement() {

        when(repository.findById(1L))
                .thenReturn(Optional.of(
                        promotion(1L, "Diciembre")
                ));

        when(repository.existsOverlapping(
                START, END, 1L
        )).thenReturn(true);

        assertThatThrownBy(() ->
                service.replacePromotion(
                        1L,
                        command("Nueva promoción")
                )
        ).isInstanceOf(ConflictException.class);

        verify(repository, never()).save(any());
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe evitar modificaciones cuando no existen cambios")
    void shouldAvoidUnnecessaryUpdate() {

        PromotionWindow current = promotion(1L, "Diciembre");

        when(repository.findById(1L))
                .thenReturn(Optional.of(current));

        assertThat(service.replacePromotion(
                1L,
                command("Diciembre")
        )).isEqualTo(current);

        verify(repository, never()).save(any());
        verifyNoInteractions(auditPort);
    }

    @ParameterizedTest
    @CsvSource({
            "-1,20",
            "0,0",
            "0,101",
            "2147483647,100"
    })
    @DisplayName("Debe rechazar parámetros de paginación inválidos")
    void shouldRejectInvalidPagination(int page, int size) {

        assertThatThrownBy(() ->
                service.listPromotions(page, size)
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Debe rechazar un comando nulo")
    void shouldRejectNullCommand() {

        assertThatThrownBy(() ->
                service.createPromotion(null)
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    @Test
    @DisplayName("Debe rechazar un identificador inválido")
    void shouldRejectInvalidId() {

        assertThatThrownBy(() ->
                service.getPromotion(0L)
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository);
    }

    private PromotionCommand command(String name) {

        return new PromotionCommand(
                name,
                START,
                END,
                new BigDecimal("10"),
                new BigDecimal("50"),
                new BigDecimal("5"),
                5L
        );
    }

    private PromotionWindow promotion(Long id, String name) {

        return new PromotionWindow(
                id,
                name,
                START,
                END,
                new BigDecimal("10"),
                new BigDecimal("50"),
                new BigDecimal("5")
        );
    }
}
