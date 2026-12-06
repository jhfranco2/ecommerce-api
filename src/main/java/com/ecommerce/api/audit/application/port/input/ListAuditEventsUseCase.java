package com.ecommerce.api.audit.application.port.input;

import com.ecommerce.api.audit.application.dto.AuditPage;
import com.ecommerce.api.audit.application.dto.AuditQuery;

/** Permite consultar el historial de eventos. */
public interface ListAuditEventsUseCase {
    AuditPage execute(AuditQuery query);
}
