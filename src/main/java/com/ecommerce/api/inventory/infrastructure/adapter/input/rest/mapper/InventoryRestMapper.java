package com.ecommerce.api.inventory.infrastructure.adapter.input.rest.mapper;

import com.ecommerce.api.inventory.application.dto.CreateMovementCommand;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.request.CreateMovementRequest;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.response.InventoryResponse;
import com.ecommerce.api.inventory.infrastructure.adapter.input.rest.response.MovementResponse;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Convierte las solicitudes y respuestas de inventario.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface InventoryRestMapper {

    InventoryResponse toResponse(Inventory inventory);

    MovementResponse toResponse(InventoryMovement movement);

    @Mapping(source = "productId", target = "productId")
    @Mapping(source = "actorId", target = "actorId")
    CreateMovementCommand toCommand(
            CreateMovementRequest request,
            Long productId,
            Long actorId
    );
}