
package com.ecommerce.api.user.infrastructure.adapter.output.persistence.mapper;

import com.ecommerce.api.user.domain.model.UserAccount;
import com.ecommerce.api.user.infrastructure.adapter.output.persistence.entity.UserEntity;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Convierte las entidades de usuario en modelos
 * de dominio y viceversa.
 */
@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface UserPersistenceMapper {

    UserAccount toDomain(UserEntity entity);

    UserEntity toEntity(UserAccount user);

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
