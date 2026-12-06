package com.ecommerce.api.shared.application.port.output;

import java.util.Map;

/** Puerto para registrar cambios de negocio en la transacción de origen. */
public interface AuditPort {
    /** Los valores deben ser seleccionados explícitamente y no incluir secretos. */
    void record(Long userId, String actionName, String entityName, Long entityId,
                Map<String, Object> oldData, Map<String, Object> newData);
}
