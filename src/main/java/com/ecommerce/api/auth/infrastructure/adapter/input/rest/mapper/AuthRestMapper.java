
package com.ecommerce.api.auth.infrastructure.adapter.input.rest.mapper;

import com.ecommerce.api.auth.application.dto.LoginCommand;
import com.ecommerce.api.auth.application.dto.RegisterCustomerCommand;
import com.ecommerce.api.auth.application.dto.TokenResult;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.request.LoginRequest;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.request.RegisterCustomerRequest;
import com.ecommerce.api.auth.infrastructure.adapter.input.rest.response.TokenResponse;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Convierte solicitudes y resultados de autenticación
 * entre la aplicación y la interfaz REST.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface AuthRestMapper {

    RegisterCustomerCommand toCommand(
            RegisterCustomerRequest request
    );

    LoginCommand toCommand(
            LoginRequest request
    );

    TokenResponse toResponse(
            TokenResult result
    );
}
