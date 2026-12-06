package com.ecommerce.api.audit.infrastructure.adapter.output.persistence.repository;

import com.ecommerce.api.audit.infrastructure.adapter.output.persistence.entity.AuditEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Repositorio JPA para el almacenamiento y búsqueda de eventos. */
public interface AuditJpaRepository extends JpaRepository<AuditEventEntity, Long>,
        JpaSpecificationExecutor<AuditEventEntity> {
}
