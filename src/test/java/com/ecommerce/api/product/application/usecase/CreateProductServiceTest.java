
package com.ecommerce.api.product.application.usecase;

import com.ecommerce.api.product.application.dto.CreateProductCommand;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Verifica el caso de uso de creación de productos,
 * incluyendo la persistencia y el registro de auditoría.
 */
@ExtendWith(MockitoExtension.class)
class CreateProductServiceTest {

    @Mock
    private ProductRepositoryPort repository;

    @Mock
    private AuditPort auditPort;

    @InjectMocks
    private CreateProductService service;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    @Captor
    private ArgumentCaptor<Map<String, Object>> auditDataCaptor;

    @Test
    @DisplayName("Debe crear el producto y registrar su auditoría")
    void shouldCreateProductAndRecordAudit() {

        CreateProductCommand command = validCommand();

        Product savedProduct = persistedProduct();

        when(repository.findBySku("TEC-001"))
                .thenReturn(Optional.empty());

        when(repository.save(any(Product.class)))
                .thenReturn(savedProduct);

        Product result = service.execute(command);

        assertThat(result).isSameAs(savedProduct);
        assertThat(result.productId()).isEqualTo(1L);
        assertThat(result.active()).isTrue();

        InOrder order = inOrder(repository, auditPort);

        order.verify(repository)
                .findBySku("TEC-001");

        order.verify(repository)
                .save(productCaptor.capture());

        order.verify(auditPort).record(
                eq(5L),
                eq("CREATE"),
                eq("products"),
                eq(1L),
                isNull(),
                auditDataCaptor.capture()
        );

        Product capturedProduct = productCaptor.getValue();

        assertThat(capturedProduct.productId()).isNull();
        assertThat(capturedProduct.sku()).isEqualTo("TEC-001");
        assertThat(capturedProduct.name()).isEqualTo("Teclado");
        assertThat(capturedProduct.currentPrice())
                .isEqualTo(new BigDecimal("80000.00"));
        assertThat(capturedProduct.active()).isTrue();

        Map<String, Object> auditData =
                auditDataCaptor.getValue();

        assertThat(auditData)
                .hasSize(5)
                .containsEntry("sku", "TEC-001")
                .containsEntry("name", "Teclado")
                .containsEntry("description", null)
                .containsEntry(
                        "currentPrice",
                        new BigDecimal("80000.00")
                )
                .containsEntry("active", true);
    }

    @Test
    @DisplayName("Debe rechazar la creación cuando el SKU ya existe")
    void shouldRejectDuplicateSku() {

        when(repository.findBySku("TEC-001"))
                .thenReturn(Optional.of(persistedProduct()));

        assertThatThrownBy(() -> service.execute(validCommand()))
                .isInstanceOf(ConflictException.class)
                .hasMessage(
                        "Ya existe un producto con el SKU indicado."
                );

        verify(repository).findBySku("TEC-001");

        verify(repository, never())
                .save(any(Product.class));

        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe rechazar un comando nulo")
    void shouldRejectNullCommand() {

        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "Los datos del producto son obligatorios."
                );

        verifyNoInteractions(repository, auditPort);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    @DisplayName("Debe rechazar un usuario responsable inválido")
    void shouldRejectInvalidActor(Long actorId) {

        CreateProductCommand command =
                new CreateProductCommand(
                        "TEC-001",
                        "Teclado",
                        null,
                        new BigDecimal("80000"),
                        actorId
                );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "El identificador del usuario responsable es inválido."
                );

        verifyNoInteractions(repository, auditPort);
    }

    @Test
    @DisplayName("Debe rechazar un producto que incumple las reglas del dominio")
    void shouldRejectInvalidProduct() {

        CreateProductCommand command =
                new CreateProductCommand(
                        "TEC-001",
                        "Teclado",
                        null,
                        new BigDecimal("-1000"),
                        5L
                );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El precio no puede ser negativo.");

        verifyNoInteractions(repository, auditPort);
    }

    @Test
    @DisplayName("No debe registrar auditoría cuando falla la persistencia")
    void shouldNotRecordAuditWhenPersistenceFails() {

        RuntimeException failure =
                new RuntimeException("Error de persistencia.");

        when(repository.findBySku("TEC-001"))
                .thenReturn(Optional.empty());

        when(repository.save(any(Product.class)))
                .thenThrow(failure);

        assertThatThrownBy(() -> service.execute(validCommand()))
                .isSameAs(failure);

        verify(repository).save(any(Product.class));

        verifyNoInteractions(auditPort);
    }

    @Test
    @DisplayName("Debe propagar el error cuando falla el registro de auditoría")
    void shouldPropagateAuditFailure() {

        RuntimeException failure =
                new RuntimeException("Error de auditoría.");

        when(repository.findBySku("TEC-001"))
                .thenReturn(Optional.empty());

        when(repository.save(any(Product.class)))
                .thenReturn(persistedProduct());

        doThrow(failure).when(auditPort).record(
                eq(5L),
                eq("CREATE"),
                eq("products"),
                eq(1L),
                isNull(),
                anyMap()
        );

        assertThatThrownBy(() -> service.execute(validCommand()))
                .isSameAs(failure);

        verify(repository).save(any(Product.class));
    }

    /**
     * Construye los datos válidos para solicitar
     * la creación de un producto.
     */
    private CreateProductCommand validCommand() {

        return new CreateProductCommand(
                "  TEC-001  ",
                "Teclado",
                null,
                new BigDecimal("80000"),
                5L
        );
    }

    /**
     * Representa el producto retornado por la persistencia
     * después de asignar su identificador.
     */
    private Product persistedProduct() {

        return new Product(
                1L,
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("80000"),
                true
        );
    }
}
