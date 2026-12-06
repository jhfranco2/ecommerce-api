
package com.ecommerce.api.product.application.usecase;

import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.shared.domain.exception.BusinessException;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Verifica las reglas de consulta y visibilidad
 * de los productos del catálogo comercial.
 */
@ExtendWith(MockitoExtension.class)
class GetProductServiceTest {

    private static final Long PRODUCT_ID = 1L;

    @Mock
    private ProductRepositoryPort repository;

    @InjectMocks
    private GetProductService service;

    @Test
    @DisplayName("Debe permitir consultar un producto activo como cliente")
    void shouldReturnActiveProductForCustomer() {

        ProductResult expected = buildResult(true, 20);

        when(repository.findByIdWithStock(PRODUCT_ID))
                .thenReturn(Optional.of(expected));

        ProductResult result = service.execute(PRODUCT_ID, false);

        assertThat(result).isEqualTo(expected);

        verify(repository).findByIdWithStock(PRODUCT_ID);
    }

    @Test
    @DisplayName("Debe permitir consultar un producto activo sin existencias")
    void shouldReturnOutOfStockProduct() {

        ProductResult expected = buildResult(true, 0);

        when(repository.findByIdWithStock(PRODUCT_ID))
                .thenReturn(Optional.of(expected));

        ProductResult result = service.execute(PRODUCT_ID, false);

        assertThat(result.product().active()).isTrue();
        assertThat(result.availableStock()).isZero();
    }

    @Test
    @DisplayName("Debe permitir consultar un producto activo como administrador")
    void shouldReturnActiveProductForAdministrator() {

        ProductResult expected = buildResult(true, 20);

        when(repository.findByIdWithStock(PRODUCT_ID))
                .thenReturn(Optional.of(expected));

        ProductResult result = service.execute(PRODUCT_ID, true);

        assertThat(result).isEqualTo(expected);
    }

    @Test
    @DisplayName("Debe permitir consultar un producto inactivo como administrador")
    void shouldReturnInactiveProductForAdministrator() {

        ProductResult expected = buildResult(false, 20);

        when(repository.findByIdWithStock(PRODUCT_ID))
                .thenReturn(Optional.of(expected));

        ProductResult result = service.execute(PRODUCT_ID, true);

        assertThat(result.product().active()).isFalse();
        assertThat(result.availableStock()).isEqualTo(20);
    }

    @Test
    @DisplayName("Debe impedir que un cliente consulte un producto inactivo")
    void shouldRejectInactiveProductForCustomer() {

        ProductResult expected = buildResult(false, 20);

        when(repository.findByIdWithStock(PRODUCT_ID))
                .thenReturn(Optional.of(expected));

        assertThatThrownBy(() ->
                service.execute(PRODUCT_ID, false)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("El producto no está disponible.");

        verify(repository).findByIdWithStock(PRODUCT_ID);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Debe rechazar la consulta de un producto inexistente")
    void shouldRejectNonexistentProduct(boolean administrator) {

        when(repository.findByIdWithStock(PRODUCT_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.execute(PRODUCT_ID, administrator)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("El producto no está disponible.");

        verify(repository).findByIdWithStock(PRODUCT_ID);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    @DisplayName("Debe rechazar identificadores inválidos")
    void shouldRejectInvalidProductId(Long productId) {

        assertThatThrownBy(() ->
                service.execute(productId, false)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "El identificador del producto debe ser mayor que cero."
                )
                .satisfies(exception ->
                        assertThat(
                                ((BusinessException) exception).getCode()
                        ).isEqualTo("INVALID_REQUEST")
                );

        verifyNoInteractions(repository);
    }

    /**
     * Construye un resultado de consulta para los
     * diferentes escenarios de estado e inventario.
     */
    private ProductResult buildResult(
            boolean active,
            int availableStock
    ) {

        Product product = new Product(
                PRODUCT_ID,
                "TEC-001",
                "Teclado mecánico",
                null,
                new BigDecimal("80000.00"),
                active
        );

        return new ProductResult(product, availableStock);
    }
}
