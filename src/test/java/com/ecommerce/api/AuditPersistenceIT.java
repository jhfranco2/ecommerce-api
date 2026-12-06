package com.ecommerce.api;

import com.ecommerce.api.audit.application.dto.AuditQuery;
import com.ecommerce.api.audit.application.port.input.ListAuditEventsUseCase;
import com.ecommerce.api.shared.application.port.output.AuditPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

/** Comprueba las migraciones, columnas JSON y filtros con MySQL real. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class AuditPersistenceIT {
    @Autowired private AuditPort audit;
    @Autowired private ListAuditEventsUseCase list;

    @Test
    @DisplayName("Debe persistir el evento y recuperarlo por entidad e identificador")
    void shouldPersistAndFindEvent() {
        audit.record(null, "CREATE", "products", 5L, null, Map.of("name", "Mouse"));
        audit.record(null, "UPDATE", "products", 5L, Map.of("name", "Mouse"), Map.of("name", "Mouse USB"));
        audit.record(null, "CREATE", "users", 5L, null, Map.of("name", "Ana"));
        var result = list.execute(new AuditQuery("products", 5L, null, 0, 1));
        assertThat(result.totalElements()).isEqualTo(2);
        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).actionName()).isEqualTo("UPDATE");
        assertThat(result.items().get(0).newData()).containsEntry("name", "Mouse USB");
        assertThat(result.items().get(0).occurredAt()).isNotNull();
    }
}
