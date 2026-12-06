package com.ecommerce.api.audit.application.port.output;

import com.ecommerce.api.audit.application.dto.AuditPage;
import com.ecommerce.api.audit.application.dto.AuditQuery;
import com.ecommerce.api.audit.domain.model.AuditEvent;

/** Define las operaciones de persistencia del historial de auditoría. */
public interface AuditRepositoryPort {
    void save(AuditEvent event);
    AuditPage find(AuditQuery query);
}
