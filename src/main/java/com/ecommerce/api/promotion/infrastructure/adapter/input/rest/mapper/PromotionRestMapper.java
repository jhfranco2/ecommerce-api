package com.ecommerce.api.promotion.infrastructure.adapter.input.rest.mapper;

import com.ecommerce.api.promotion.application.dto.PromotionCommand;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;
import com.ecommerce.api.promotion.infrastructure.adapter.input.rest.request.PromotionRequest;
import com.ecommerce.api.promotion.infrastructure.adapter.input.rest.response.PromotionResponse;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Convierte las solicitudes y respuestas de promociones.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface PromotionRestMapper {

    @Mapping(source = "actorId", target = "actorId")
    PromotionCommand toCommand(
            PromotionRequest request,
            Long actorId
    );

    PromotionResponse toResponse(
            PromotionWindow promotion
    );
}