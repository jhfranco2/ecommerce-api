package com.ecommerce.api.audit.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.audit.application.dto.AuditPage;
import com.ecommerce.api.audit.application.dto.AuditQuery;
import com.ecommerce.api.audit.application.port.output.AuditRepositoryPort;
import com.ecommerce.api.audit.domain.model.AuditEvent;
import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.entity.AuditEventEntity;
import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.mapper.AuditPersistenceMapper;
import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.repository.AuditJpaRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

/** Implementa la persistencia del historial mediante Spring Data JPA. */
@Repository
public class AuditPersistenceAdapter implements AuditRepositoryPort {
    private final AuditJpaRepository repository;

    public AuditPersistenceAdapter(AuditJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(AuditEvent event) {
        repository.save(AuditPersistenceMapper.toEntity(event));
    }

    @Override
    @Transactional(readOnly = true)
    public AuditPage find(AuditQuery query) {
        Specification<AuditEventEntity> specification = (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query.entityName() != null) {
                predicates.add(builder.equal(root.get("entityName"), query.entityName()));
            }
            if (query.entityId() != null) {
                predicates.add(builder.equal(root.get("entityId"), query.entityId()));
            }
            if (query.userId() != null) {
                predicates.add(builder.equal(root.get("userId"), query.userId()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        PageRequest pageable = PageRequest.of(query.page(), query.size(),
                Sort.by(Sort.Direction.DESC, "occurredAt", "eventId"));
        var page = repository.findAll(specification, pageable);
        return new AuditPage(page.getContent().stream().map(AuditPersistenceMapper::toDomain).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }
}
