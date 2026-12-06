package com.ecommerce.api.audit.infrastructure.adapter.output.persistence.mapper;

import com.ecommerce.api.audit.domain.model.AuditEvent;
import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.entity.AuditEventEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Convierte entre el modelo de dominio y la entidad de persistencia. */
public final class AuditPersistenceMapper {
    private AuditPersistenceMapper() { }

    public static AuditEventEntity toEntity(AuditEvent event) {
        AuditEventEntity entity = new AuditEventEntity();
        entity.setEventId(event.eventId());
        entity.setUserId(event.userId());
        entity.setActionName(event.actionName());
        entity.setEntityName(event.entityName());
        entity.setEntityId(event.entityId());
        entity.setOccurredAt(LocalDateTime.ofInstant(event.occurredAt(), ZoneOffset.UTC));
        entity.setOldData(event.oldData());
        entity.setNewData(event.newData());
        return entity;
    }

    public static AuditEvent toDomain(AuditEventEntity entity) {
        return new AuditEvent(entity.getEventId(), entity.getUserId(), entity.getActionName(),
                entity.getEntityName(), entity.getEntityId(), entity.getOccurredAt().toInstant(ZoneOffset.UTC),
                entity.getOldData(), entity.getNewData());
    }
}
