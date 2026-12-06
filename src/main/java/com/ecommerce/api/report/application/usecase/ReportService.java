
package com.ecommerce.api.report.application.usecase;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.application.port.input.ListProductsUseCase;

import com.ecommerce.api.report.application.dto.CustomerFrequency;
import com.ecommerce.api.report.application.dto.ProductSales;
import com.ecommerce.api.report.application.port.input.ReportUseCase;
import com.ecommerce.api.report.application.port.output.ReportRepositoryPort;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import java.util.List;

/**
 * Implementa las consultas comerciales y estadísticas.
 */
public class ReportService implements ReportUseCase {

    private final ListProductsUseCase listProductsUseCase;
    private final ReportRepositoryPort repository;

    public ReportService(
            ListProductsUseCase listProductsUseCase,
            ReportRepositoryPort repository
    ) {
        this.listProductsUseCase = listProductsUseCase;
        this.repository = repository;
    }

    @Override
    public ProductPage activeProducts(int page, int size) {

        if (page < 0 || size < 1 || size > 100
                || (long) page * size > Integer.MAX_VALUE) {

            throw new BusinessException(
                    "INVALID_REQUEST",
                    "Los parámetros de paginación son inválidos."
            );
        }

        ProductSearchQuery query = new ProductSearchQuery(
                null,
                null,
                null,
                null,
                null,
                false,
                page,
                size
        );

        return listProductsUseCase.execute(query, true);
    }

    @Override
    public List<ProductSales> topSellingProducts() {

        return List.copyOf(
                repository.findTopSellingProducts()
        );
    }

    @Override
    public List<CustomerFrequency> frequentCustomers() {

        return List.copyOf(
                repository.findFrequentCustomers()
        );
    }
}
