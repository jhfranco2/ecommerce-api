package com.ecommerce.api.report.application.port.input;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.report.application.dto.CustomerFrequency;
import com.ecommerce.api.report.application.dto.ProductSales;

import java.util.List;

/**
 * Define las operaciones de consulta de reportes comerciales.
 */
public interface ReportUseCase {

    ProductPage activeProducts(int page, int size);

    List<ProductSales> topSellingProducts();

    List<CustomerFrequency> frequentCustomers();
}