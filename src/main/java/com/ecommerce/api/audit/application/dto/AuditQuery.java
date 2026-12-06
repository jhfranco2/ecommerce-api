package com.ecommerce.api.audit.application.dto;

/** Criterios opcionales y parámetros de paginación para la consulta de auditoría. */
public record AuditQuery(String entityName, Long entityId, Long userId, int page, int size) {
}
