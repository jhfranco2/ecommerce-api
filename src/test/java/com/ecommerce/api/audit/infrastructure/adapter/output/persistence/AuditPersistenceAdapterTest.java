package com.ecommerce.api.audit.infrastructure.adapter.output.persistence;

import com.ecommerce.api.audit.application.dto.AuditQuery;
import com.ecommerce.api.audit.domain.model.AuditEvent;
import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.adapter.AuditPersistenceAdapter;
import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.entity.AuditEventEntity;
import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.mapper.AuditPersistenceMapper;
import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.repository.AuditJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuditPersistenceAdapterTest {
    private final AuditJpaRepository repository = mock(AuditJpaRepository.class);
    private final AuditPersistenceAdapter adapter = new AuditPersistenceAdapter(repository);
    private final AuditEvent event = new AuditEvent(3L, null, "CREATE", "products", 2L,
            Instant.parse("2026-12-06T15:00:00Z"), null, Map.of("name", "Mouse"));

    @Test
    @DisplayName("Debe convertir fechas UTC y conservar los campos del evento")
    void shouldMapEvent() {
        var entity = AuditPersistenceMapper.toEntity(event);
        assertThat(entity.getOccurredAt()).isEqualTo(LocalDateTime.parse("2026-12-06T15:00:00"));
        assertThat(AuditPersistenceMapper.toDomain(entity)).isEqualTo(event);
    }

    @Test
    @DisplayName("Debe delegar el almacenamiento del evento a JPA")
    void shouldSaveEvent() {
        adapter.save(event);
        var captor = ArgumentCaptor.forClass(AuditEventEntity.class);
        verify(repository).save(captor.capture());
        assertThat(AuditPersistenceMapper.toDomain(captor.getValue())).isEqualTo(event);
    }

    @Test
    @DisplayName("Debe aplicar paginación y ordenar por fecha e identificador descendentes")
    void shouldQueryWithDescendingSort() {
        var pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "occurredAt", "eventId"));
        when(repository.findAll(org.mockito.ArgumentMatchers.<Specification<AuditEventEntity>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(AuditPersistenceMapper.toEntity(event)), pageable, 1));
        var result = adapter.find(new AuditQuery("products", 2L, null, 0, 20));
        assertThat(result.items()).containsExactly(event);
        assertThat(result.totalElements()).isEqualTo(1);
        verify(repository).findAll(org.mockito.ArgumentMatchers.<Specification<AuditEventEntity>>any(), eq(pageable));
    }
}
