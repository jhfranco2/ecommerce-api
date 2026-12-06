
package com.ecommerce.api.report.application.usecase;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.application.port.input.ListProductsUseCase;
import com.ecommerce.api.product.domain.model.Product;

import com.ecommerce.api.report.application.dto.CustomerFrequency;
import com.ecommerce.api.report.application.dto.ProductSales;
import com.ecommerce.api.report.application.port.output.ReportRepositoryPort;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Verifica las operaciones de consulta
 * de reportes administrativos.
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ListProductsUseCase listProductsUseCase;

    @Mock
    private ReportRepositoryPort repository;

    @InjectMocks
    private ReportService service;

    @Test
    @DisplayName("Debe consultar productos activos incluyendo agotados")
    void shouldFindActiveProducts() {

        Product product = new Product(
                1L,
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("85000.00"),
                true
        );

        ProductPage expected = new ProductPage(
                List.of(new ProductResult(product, 0)),
                0,
                20,
                1
        );

        ProductSearchQuery query = new ProductSearchQuery(
                null, null, null, null,
                null, false, 0, 20
        );

        when(listProductsUseCase.execute(query, true))
                .thenReturn(expected);

        assertThat(service.activeProducts(0, 20))
                .isEqualTo(expected);

        verify(listProductsUseCase).execute(query, true);

        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @CsvSource({
            "-1,20",
            "0,0",
            "0,101",
            "2147483647,100"
    })
    @DisplayName("Debe rechazar paginación inválida")
    void shouldRejectInvalidPagination(
            int page,
            int size
    ) {

        assertThatThrownBy(() ->
                service.activeProducts(page, size)
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(
                listProductsUseCase,
                repository
        );
    }

    @Test
    @DisplayName("Debe consultar los productos más vendidos")
    void shouldFindTopSellingProducts() {

        List<ProductSales> expected = List.of(
                new ProductSales(
                        1L, "TEC-001", "Teclado", 25
                ),
                new ProductSales(
                        2L, "MOU-001", "Mouse", 15
                )
        );

        when(repository.findTopSellingProducts())
                .thenReturn(expected);

        assertThat(service.topSellingProducts())
                .containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("Debe retornar una lista vacía cuando no existen ventas")
    void shouldReturnEmptySales() {

        when(repository.findTopSellingProducts())
                .thenReturn(List.of());

        assertThat(service.topSellingProducts())
                .isEmpty();
    }

    @Test
    @DisplayName("Debe consultar los compradores más frecuentes")
    void shouldFindFrequentCustomers() {

        List<CustomerFrequency> expected = List.of(
                new CustomerFrequency(
                        2L, "María Pérez", 8
                ),
                new CustomerFrequency(
                        3L, "Juan García", 5
                )
        );

        when(repository.findFrequentCustomers())
                .thenReturn(expected);

        assertThat(service.frequentCustomers())
                .containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("Debe retornar una lista vacía cuando no existen compradores")
    void shouldReturnEmptyCustomers() {

        when(repository.findFrequentCustomers())
                .thenReturn(List.of());

        assertThat(service.frequentCustomers())
                .isEmpty();
    }
}
