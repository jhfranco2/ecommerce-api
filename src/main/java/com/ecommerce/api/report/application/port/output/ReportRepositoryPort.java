package com.ecommerce.api.report.application.port.output;

import com.ecommerce.api.report.application.dto.CustomerFrequency;
import com.ecommerce.api.report.application.dto.ProductSales;

import java.util.List;

/**
 * Define las consultas estadísticas del comercio electrónico.
 */
public interface ReportRepositoryPort {

    List<ProductSales> findTopSellingProducts();

    List<CustomerFrequency> findFrequentCustomers();
}