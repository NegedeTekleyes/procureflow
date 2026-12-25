
package com.procureflow.repository;

import com.procureflow.entites.AuditLog;
import com.procureflow.enums.AuditEntityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface AuditLogRepository extends
        JpaRepository<AuditLog, Long>,
        JpaSpecificationExecutor<AuditLog> {

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
            AuditEntityType entityType,
            Long entityId
    );

    List<AuditLog> findByActorIdOrderByCreatedAtDesc(
            Long actorId
    );

    /**
     * Fetch the actor together with each audit record.
     * This avoids repeated database queries when mapping actor details.
     */
    @Override
    @EntityGraph(attributePaths = "actor")
    Page<AuditLog> findAll(
            org.springframework.data.jpa.domain.Specification<AuditLog> specification,
            Pageable pageable
    );
}
