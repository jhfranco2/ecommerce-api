
package com.ecommerce.api.product.application.usecase;

import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.dto.UpdateProductCommand;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Verifica las reglas de actualización parcial,
 * desactivación lógica y auditoría de productos.
 */
@ExtendWith(MockitoExtension.class)
class ProductMutationServiceTest {

    @Mock
    private ProductRepositoryPort repository;

    @Mock
    private AuditPort auditPort;

    @InjectMocks
    private ProductMutationService service;

    @Test
    @DisplayName("Debe actualizar únicamente el precio")
    void shouldUpdateOnlyPrice() {

        Product current = buildProduct();

        Product updated = current.update(
                current.sku(),
                current.name(),
                current.description(),
                new BigDecimal("95000"),
                true
        );

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(current));

        when(repository.save(updated))
                .thenReturn(updated);

        when(repository.findByIdWithStock(1L))
                .thenReturn(Optional.of(
                        new ProductResult(updated, 20)
                ));

        UpdateProductCommand command = new UpdateProductCommand(
                1L, null, null, null, false,
                new BigDecimal("95000"), null, 5L
        );

        ProductResult result = service.execute(command);

        assertThat(result.product().currentPrice())
                .isEqualByComparingTo("95000");

        assertThat(result.product().name())
                .isEqualTo(current.name());

        assertThat(result.product().description())
                .isEqualTo(current.description());

        assertThat(result.availableStock()).isEqualTo(20);

        verify(repository).save(updated);

        verify(auditPort).record(
                eq(5L),
                eq("UPDATE"),
                eq("products"),
                eq(1L),
                argThat(data -> current.currentPrice()
                        .equals(data.get("currentPrice"))),
                argThat(data -> updated.currentPrice()
                        .equals(data.get("currentPrice")))
        );
    }

    @Test
    @DisplayName("Debe permitir eliminar la descripción")
    void shouldClearDescription() {

        Product current = buildProduct();

        Product updated = current.update(
                current.sku(),
                current.name(),
                null,
                current.currentPrice(),
                true
        );

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(current));

        when(repository.save(updated))
                .thenReturn(updated);

        when(repository.findByIdWithStock(1L))
                .thenReturn(Optional.of(
                        new ProductResult(updated, 20)
                ));

        UpdateProductCommand command = new UpdateProductCommand(
                1L, null, null, null,
                true, null, null, 5L
        );

        ProductResult result = service.execute(command);

        assertThat(result.product().description()).isNull();

        verify(auditPort).record(
                eq(5L),
                eq("UPDATE"),
                eq("products"),
                eq(1L),
                argThat(data ->
                        current.description().equals(data.get("description"))
                ),
                argThat(data ->
                        data.containsKey("description")
                                && data.get("description") == null
                )
        );
    }

    @Test
    @DisplayName("Debe rechazar un SKU perteneciente a otro producto")
    void shouldRejectDuplicatedSku() {

        Product current = buildProduct();

        Product existing = new Product(
                2L,
                "TEC-002",
                "Otro teclado",
                null,
                new BigDecimal("50000"),
                true
        );

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(current));

        when(repository.findBySku("TEC-002"))
                .thenReturn(Optional.of(existing));

        UpdateProductCommand command = new UpdateProductCommand(
                1L, "TEC-002", null, null,
                false, null, null, 5L
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(ConflictException.class);

        verify(repository, never()).save(any(Product.class));
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe evitar escrituras cuando no existen cambios")
    void shouldAvoidUnnecessaryUpdates() {

        Product current = buildProduct();

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(current));

        when(repository.findByIdWithStock(1L))
                .thenReturn(Optional.of(
                        new ProductResult(current, 20)
                ));

        UpdateProductCommand command = new UpdateProductCommand(
                1L, null, current.name(), null,
                false, null, null, 5L
        );

        ProductResult result = service.execute(command);

        assertThat(result.product()).isEqualTo(current);

        verify(repository, never()).save(any(Product.class));
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe desactivar el producto y registrar auditoría")
    void shouldDeactivateProduct() {

        Product current = buildProduct();
        Product deactivated = current.deactivate();

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(current));

        when(repository.save(deactivated))
                .thenReturn(deactivated);

        service.execute(1L, 5L);

        verify(repository).save(deactivated);

        verify(auditPort).record(
                eq(5L),
                eq("DEACTIVATE"),
                eq("products"),
                eq(1L),
                argThat(data -> Boolean.TRUE.equals(data.get("active"))),
                argThat(data -> Boolean.FALSE.equals(data.get("active")))
        );
    }

    @Test
    @DisplayName("Debe permitir desactivar nuevamente un producto inactivo")
    void shouldAllowRepeatedDeactivation() {

        Product current = buildProduct().deactivate();

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(current));

        service.execute(1L, 5L);

        verify(repository, never()).save(any(Product.class));
        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe rechazar la actualización de un producto inexistente")
    void shouldRejectUpdateForMissingProduct() {

        when(repository.findByIdForUpdate(99L))
                .thenReturn(Optional.empty());

        UpdateProductCommand command = new UpdateProductCommand(
                99L, null, "Nuevo nombre", null,
                false, null, null, 5L
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe rechazar la desactivación de un producto inexistente")
    void shouldRejectDeactivationForMissingProduct() {

        when(repository.findByIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(99L, 5L))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe rechazar una actualización sin campos")
    void shouldRejectEmptyUpdate() {

        UpdateProductCommand command = new UpdateProductCommand(
                1L, null, null, null,
                false, null, null, 5L
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "Debe proporcionar al menos un campo para actualizar."
                );

        verifyNoInteractions(repository, auditPort);
    }

    @Test
    @DisplayName("Debe rechazar un comando nulo")
    void shouldRejectNullCommand() {

        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    @DisplayName("Debe rechazar identificadores de producto inválidos")
    void shouldRejectInvalidProductId(Long productId) {

        assertThatThrownBy(() -> service.execute(productId, 5L))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    @DisplayName("Debe rechazar identificadores de usuario inválidos")
    void shouldRejectInvalidActorId(Long actorId) {

        assertThatThrownBy(() -> service.execute(1L, actorId))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(repository, auditPort);
    }

    @Test
    @DisplayName("Debe rechazar precios negativos durante la actualización")
    void shouldRejectNegativePrice() {

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(buildProduct()));

        UpdateProductCommand command = new UpdateProductCommand(
                1L, null, null, null,
                false, new BigDecimal("-1000"), null, 5L
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(BusinessException.class);

        verify(repository, never()).save(any(Product.class));
        verifyNoInteractions(auditPort);
    }

    private Product buildProduct() {

        return new Product(
                1L,
                "TEC-001",
                "Teclado",
                "Descripción original",
                new BigDecimal("80000.00"),
                true
        );
    }
}
