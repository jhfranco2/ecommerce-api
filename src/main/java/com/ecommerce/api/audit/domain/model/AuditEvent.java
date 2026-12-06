package com.ecommerce.api.audit.domain.model;

import java.time.Instant;
import java.util.Map;

/** Representa el historial de un cambio sobre un registro de negocio. */
public record AuditEvent(Long eventId, Long userId, String actionName,
                         String entityName, Long entityId, Instant occurredAt,
                         Map<String, Object> oldData, Map<String, Object> newData) {
}
