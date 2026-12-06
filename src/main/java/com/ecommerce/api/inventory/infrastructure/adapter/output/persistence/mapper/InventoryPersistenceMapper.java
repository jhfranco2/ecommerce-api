
package com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.mapper;

import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.entity.InventoryEntity;
import com.ecommerce.api.inventory.infrastructure.adapter.output.persistence.entity.InventoryMovementEntity;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Convierte las entidades de inventario en modelos de dominio.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface InventoryPersistenceMapper {

    /**
     * Construye explícitamente el modelo de inventario
     * preservando sus reglas de dominio.
     */
    default Inventory toDomain(InventoryEntity entity) {

        if (entity == null) {
            return null;
        }

        return new Inventory(
                entity.getProductId(),
                entity.getAvailableStock()
        );
    }

    InventoryMovement toDomain(InventoryMovementEntity entity);

    InventoryMovementEntity toEntity(InventoryMovement movement);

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
