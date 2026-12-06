
package com.ecommerce.api.user.infrastructure.adapter.input.rest.mapper;

import com.ecommerce.api.user.application.dto.UpdateUserCommand;
import com.ecommerce.api.user.application.dto.UserResult;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.request.UpdateUserRequest;
import com.ecommerce.api.user.infrastructure.adapter.input.rest.response.UserResponse;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Convierte las solicitudes y resultados de usuarios
 * entre la interfaz REST y la capa de aplicación.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface UserRestMapper {

    UserResponse toResponse(UserResult result);

    @Mapping(source = "userId", target = "userId")
    @Mapping(source = "actorId", target = "actorId")
    UpdateUserCommand toUpdateCommand(
            UpdateUserRequest request,
            Long userId,
            Long actorId
    );
}
