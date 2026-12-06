
package com.ecommerce.api.product.application.usecase;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ForbiddenException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Verifica las reglas de validación, autorización
 * y búsqueda multicriterio del catálogo comercial.
 */
@ExtendWith(MockitoExtension.class)
class ListProductsServiceTest {

    @Mock
    private ProductRepositoryPort repository;

    @InjectMocks
    private ListProductsService service;

    @Test
    @DisplayName("Debe buscar productos aplicando múltiples criterios")
    void shouldSearchProducts() {

        ProductSearchQuery query = new ProductSearchQuery(
                null,
                "USB",
                new BigDecimal("20000"),
                new BigDecimal("80000"),
                true,
                false,
                0,
                20
        );

        Product product = new Product(
                1L,
                "USB-001",
                "Hub USB",
                null,
                new BigDecimal("50000"),
                true
        );

        ProductPage expected = new ProductPage(
                List.of(new ProductResult(product, 15)),
                0,
                20,
                1
        );

        when(repository.search(query))
                .thenReturn(expected);

        ProductPage result = service.execute(query, false);

        assertThat(result).isEqualTo(expected);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).availableStock())
                .isEqualTo(15);

        verify(repository).search(query);
    }

    @Test
    @DisplayName("Debe permitir incluir inactivos como administrador")
    void shouldAllowInactiveProductsForAdministrator() {

        ProductSearchQuery query = new ProductSearchQuery(
                null, null, null, null,
                null, true, 0, 20
        );

        ProductPage expected = new ProductPage(
                List.of(), 0, 20, 0
        );

        when(repository.search(query))
                .thenReturn(expected);

        assertThat(service.execute(query, true))
                .isEqualTo(expected);

        verify(repository).search(query);
    }

    @Test
    @DisplayName("Debe rechazar la consulta de inactivos como cliente")
    void shouldRejectInactiveProductsForCustomer() {

        ProductSearchQuery query = new ProductSearchQuery(
                null, null, null, null,
                null, true, 0, 20
        );

        assertThatThrownBy(() ->
                service.execute(query, false)
        )
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(
                        "No tiene permisos para consultar productos inactivos."
                );

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Debe aceptar una búsqueda sin filtros")
    void shouldAcceptSearchWithoutFilters() {

        ProductSearchQuery query = new ProductSearchQuery(
                null, null, null, null,
                null, false, 0, 20
        );

        ProductPage expected = new ProductPage(
                List.of(), 0, 20, 0
        );

        when(repository.search(query))
                .thenReturn(expected);

        assertThat(service.execute(query, false))
                .isEqualTo(expected);

        verify(repository).search(query);
    }

    @ParameterizedTest
    @MethodSource("invalidQueries")
    @DisplayName("Debe rechazar criterios de búsqueda inválidos")
    void shouldRejectInvalidQueries(ProductSearchQuery query) {

        assertThatThrownBy(() ->
                service.execute(query, false)
        )
                .isInstanceOf(BusinessException.class)
                .satisfies(exception ->
                        assertThat(
                                ((BusinessException) exception).getCode()
                        ).isEqualTo("INVALID_REQUEST")
                );

        verifyNoInteractions(repository);
    }

    /**
     * Proporciona criterios inválidos para verificar
     * las diferentes reglas de validación.
     */
    private static Stream<ProductSearchQuery> invalidQueries() {

        return Stream.of(

                // Consulta nula.
                null,

                // Número de página negativo.
                new ProductSearchQuery(
                        null, null, null, null,
                        null, false, -1, 20
                ),

                // Tamaño de página igual a cero.
                new ProductSearchQuery(
                        null, null, null, null,
                        null, false, 0, 0
                ),

                // Tamaño de página superior al permitido.
                new ProductSearchQuery(
                        null, null, null, null,
                        null, false, 0, 101
                ),

                // SKU vacío.
                new ProductSearchQuery(
                        "", null, null, null,
                        null, false, 0, 20
                ),

                // SKU superior a 64 caracteres.
                new ProductSearchQuery(
                        "A".repeat(65), null, null, null,
                        null, false, 0, 20
                ),

                // Nombre compuesto únicamente por espacios.
                new ProductSearchQuery(
                        null, " ", null, null,
                        null, false, 0, 20
                ),

                // Nombre superior a 150 caracteres.
                new ProductSearchQuery(
                        null, "A".repeat(151), null, null,
                        null, false, 0, 20
                ),

                // Precio mínimo negativo.
                new ProductSearchQuery(
                        null, null,
                        new BigDecimal("-1"), null,
                        null, false, 0, 20
                ),

                // Precio máximo superior al permitido.
                new ProductSearchQuery(
                        null, null, null,
                        new BigDecimal("1000000000000"),
                        null, false, 0, 20
                ),

                // Precio con más de dos decimales significativos.
                new ProductSearchQuery(
                        null, null,
                        new BigDecimal("100.123"), null,
                        null, false, 0, 20
                ),

                // Precio mínimo superior al precio máximo.
                new ProductSearchQuery(
                        null, null,
                        new BigDecimal("80000"),
                        new BigDecimal("20000"),
                        null, false, 0, 20
                )
        );
    }
}
