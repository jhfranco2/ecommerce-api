
package com.ecommerce.api.user.infrastructure.adapter.input.rest.mapper;

import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.response.UserResponse;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Convierte los resultados de aplicación en
 * representaciones públicas de usuario.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface UserRestMapper {

    UserResponse toResponse(UserResult result);
}
