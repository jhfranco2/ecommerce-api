package com.ecommerce.api.report.infrastructure.adapter.input.rest.mapper;

import com.ecommerce.api.report.application.dto.CustomerFrequency;
import com.ecommerce.api.report.application.dto.ProductSales;

import com.ecommerce.api.report.infrastructure.adapter.input.rest.response.CustomerFrequencyResponse;
import com.ecommerce.api.report.infrastructure.adapter.input.rest.response.ProductSalesResponse;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Convierte los resultados estadísticos
 * en representaciones públicas de la API.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ReportRestMapper {

    ProductSalesResponse toResponse(ProductSales result);

    CustomerFrequencyResponse toResponse(CustomerFrequency result);
}