package com.ecommerce.api.audit.infrastructure.adapter.input.rest.response;

import com.ecommerce.api.audit.domain.model.AuditEvent;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;

/** Representa un evento de auditoría en el contrato HTTP. */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record AuditEventResponse(Long eventId, Long userId, String actionName, String entityName,
                                 Long entityId, Instant occurredAt, Map<String, Object> oldData,
                                 Map<String, Object> newData) {
    public static AuditEventResponse from(AuditEvent event) {
        return new AuditEventResponse(event.eventId(), event.userId(), event.actionName(),
                event.entityName(), event.entityId(), event.occurredAt(), event.oldData(), event.newData());
    }
}
