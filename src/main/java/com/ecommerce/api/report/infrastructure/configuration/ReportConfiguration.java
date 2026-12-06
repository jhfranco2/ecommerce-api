package com.ecommerce.api.report.infrastructure.configuration;

import com.ecommerce.api.product.application.port.input.ListProductsUseCase;

import com.ecommerce.api.report.application.port.input.ReportUseCase;
import com.ecommerce.api.report.application.port.output.ReportRepositoryPort;
import com.ecommerce.api.report.application.usecase.ReportService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura los casos de uso del módulo de reportes.
 */
@Configuration(proxyBeanMethods = false)
public class ReportConfiguration {

    @Bean
    public ReportUseCase reportUseCase(
            ListProductsUseCase listProductsUseCase,
            ReportRepositoryPort repository
    ) {

        return new ReportService(
                listProductsUseCase,
                repository
        );
    }
}