package com.ecommerce.api.audit.application.usecase;

import com.ecommerce.api.audit.application.dto.AuditPage;
import com.ecommerce.api.audit.application.dto.AuditQuery;
import com.ecommerce.api.audit.application.port.input.ListAuditEventsUseCase;
import com.ecommerce.api.audit.application.port.output.AuditRepositoryPort;
import com.ecommerce.api.audit.domain.model.AuditEvent;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Registra cambios de negocio y valida los criterios de consulta. */
public class AuditService implements AuditPort, ListAuditEventsUseCase {
    private final AuditRepositoryPort repository;
    private final Clock clock;

    public AuditService(AuditRepositoryPort repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void record(Long userId, String actionName, String entityName, Long entityId,
                       Map<String, Object> oldData, Map<String, Object> newData) {
        if (invalidText(actionName, 50) || invalidText(entityName, 64)
                || entityId == null || entityId < 1 || invalidId(userId)) {
            throw invalidRequest("Los datos del evento de auditoría son inválidos.");
        }
        repository.save(new AuditEvent(null, userId, actionName, entityName, entityId,
                clock.instant(), safeSnapshot(oldData), safeSnapshot(newData)));
    }

    @Override
    public AuditPage execute(AuditQuery query) {
        if (query.page() < 0 || query.size() < 1 || query.size() > 100
                || invalidId(query.entityId()) || invalidId(query.userId())
                || (query.entityName() != null && invalidText(query.entityName(), 64))) {
            throw invalidRequest("Los filtros o parámetros de paginación son inválidos.");
        }
        return repository.find(query);
    }

    private static boolean invalidText(String text, int max) {
        return text == null || text.isBlank() || text.length() > max;
    }

    private static boolean invalidId(Long id) {
        return id != null && id < 1;
    }

    private static BusinessException invalidRequest(String detail) {
        return new BusinessException("INVALID_REQUEST", detail);
    }

    /** Copia los valores admitidos y omite claves sensibles, incluso anidadas. */
    private static Map<String, Object> safeSnapshot(Map<?, ?> source) {
        if (source == null) {
            return null;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (var entry : source.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw invalidRequest("Las claves de auditoría deben ser texto.");
            }
            if (!isSensitive(key)) {
                result.put(key, safeValue(entry.getValue()));
            }
        }
        return Collections.unmodifiableMap(result);
    }

    private static boolean isSensitive(String key) {
        String normalized = java.text.Normalizer.normalize(key, java.text.Normalizer.Form.NFD)
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return normalized.contains("password") || normalized.contains("passwd")
                || normalized.contains("contrasena") || normalized.contains("token")
                || normalized.contains("secret") || normalized.contains("credential")
                || normalized.contains("authorization") || normalized.contains("hash")
                || normalized.contains("apikey") || normalized.equals("pwd")
                || normalized.equals("cookie") || normalized.equals("setcookie");
    }

    private static Object safeValue(Object value) {
        if (value == null || value instanceof String || value instanceof Boolean
                || value instanceof Integer || value instanceof Long
                || value instanceof Short || value instanceof Byte
                || value instanceof java.math.BigDecimal || value instanceof java.math.BigInteger) {
            return value;
        }
        if (value instanceof Float f && Float.isFinite(f)) {
            return value;
        }
        if (value instanceof Double d && Double.isFinite(d)) {
            return value;
        }
        if (value instanceof Map<?, ?> map) {
            return safeSnapshot(map);
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>();
            for (Object item : list) {
                result.add(safeValue(item));
            }
            return Collections.unmodifiableList(result);
        }
        throw invalidRequest("La auditoría solo admite valores compatibles con JSON.");
    }
}
