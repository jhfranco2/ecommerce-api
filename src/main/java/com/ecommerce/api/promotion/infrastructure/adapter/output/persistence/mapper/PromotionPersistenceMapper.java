
package com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.mapper;

import com.ecommerce.api.promotion.domain.model.PromotionWindow;
import com.ecommerce.api.promotion.infrastructure.adapter.output.persistence.entity.PromotionEntity;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Convierte entidades y modelos promocionales
 * utilizando UTC para las fechas de persistencia.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface PromotionPersistenceMapper {

    PromotionWindow toDomain(PromotionEntity entity);

    PromotionEntity toEntity(PromotionWindow promotion);

    default Instant toInstant(LocalDateTime value) {

        return value == null
                ? null
                : value.toInstant(ZoneOffset.UTC);
    }

    default LocalDateTime toLocalDateTime(Instant value) {

        return value == null
                ? null
                : LocalDateTime.ofInstant(value, ZoneOffset.UTC);
    }
}
