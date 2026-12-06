package com.ecommerce.api.audit.application.dto;

import com.ecommerce.api.audit.domain.model.AuditEvent;
import java.util.List;

/** Resultado paginado independiente del mecanismo de persistencia. */
public record AuditPage(List<AuditEvent> items, int page, int size, long totalElements) {
    public AuditPage {
        items = List.copyOf(items);
    }
}
