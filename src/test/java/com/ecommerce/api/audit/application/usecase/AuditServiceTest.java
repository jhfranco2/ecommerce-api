package com.ecommerce.api.audit.application.usecase;

import com.ecommerce.api.audit.application.dto.AuditPage;
import com.ecommerce.api.audit.application.dto.AuditQuery;
import com.ecommerce.api.audit.application.port.output.AuditRepositoryPort;
import com.ecommerce.api.audit.domain.model.AuditEvent;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditServiceTest {
    private final Instant now = Instant.parse("2026-12-06T15:00:00Z");
    private AuditRepositoryPort repository;
    private AuditService service;

    @BeforeEach
    void setUp() {
        repository = mock(AuditRepositoryPort.class);
        service = new AuditService(repository, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("Debe registrar el actor, la acción y los valores del cambio")
    void shouldRecordEvent() {
        service.record(1L, "UPDATE", "products", 2L, Map.of("name", "Mouse"), Map.of("name", "Mouse USB"));
        var captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(repository).save(captor.capture());
        var event = captor.getValue();
        assertThat(event.eventId()).isNull();
        assertThat(event.userId()).isEqualTo(1L);
        assertThat(event.actionName()).isEqualTo("UPDATE");
        assertThat(event.entityName()).isEqualTo("products");
        assertThat(event.entityId()).isEqualTo(2L);
        assertThat(event.occurredAt()).isEqualTo(now);
        assertThat(event.oldData()).containsEntry("name", "Mouse");
        assertThat(event.newData()).containsEntry("name", "Mouse USB");
    }

    @Test
    @DisplayName("Debe omitir credenciales y tokens incluso en objetos anidados")
    void shouldRemoveSensitiveData() {
        service.record(null, "CREATE", "users", 2L, null,
                Map.of("password_hash", "privado", "name", "Ana", "nested",
                        List.of(Map.of("accessToken", "privado", "active", true))));
        var captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(repository).save(captor.capture());
        var event = captor.getValue();
        assertThat(event.userId()).isNull();
        assertThat(event.oldData()).isNull();
        assertThat(event.newData()).containsOnlyKeys("name", "nested");
        assertThat(event.newData().get("nested")).isEqualTo(List.of(Map.of("active", true)));
    }

    @Test
    @DisplayName("Debe rechazar un evento con identificador inválido")
    void shouldRejectInvalidEvent() {
        assertThatThrownBy(() -> service.record(1L, "UPDATE", "products", 0L, null, null))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Debe rechazar objetos arbitrarios en los datos de auditoría")
    void shouldRejectUnsupportedSnapshot() {
        assertThatThrownBy(() -> service.record(1L, "UPDATE", "products", 2L, null, Map.of("object", new Object())))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Debe delegar la consulta con filtros válidos")
    void shouldListEvents() {
        var query = new AuditQuery("products", 2L, 1L, 0, 20);
        var page = new AuditPage(List.of(), 0, 20, 0);
        when(repository.find(query)).thenReturn(page);
        assertThat(service.execute(query)).isEqualTo(page);
        verify(repository).find(query);
    }

    @ParameterizedTest
    @MethodSource("invalidQueries")
    @DisplayName("Debe rechazar filtros o paginación inválidos")
    void shouldRejectInvalidQuery(AuditQuery query) {
        assertThatThrownBy(() -> service.execute(query)).isInstanceOf(BusinessException.class);
        verifyNoInteractions(repository);
    }

    static Stream<AuditQuery> invalidQueries() {
        return Stream.of(new AuditQuery(null, null, null, -1, 20),
                new AuditQuery(null, null, null, 0, 0),
                new AuditQuery(null, null, null, 0, 101),
                new AuditQuery(null, 0L, null, 0, 20),
                new AuditQuery(null, null, -1L, 0, 20),
                new AuditQuery(" ", null, null, 0, 20),
                new AuditQuery("a".repeat(65), null, null, 0, 20));
    }
}
