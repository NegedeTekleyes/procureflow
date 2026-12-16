package com.procureflow.audit.repository;

import com.procureflow.audit.domain.AuditEntityType;
import com.procureflow.audit.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
            AuditEntityType entityType,
            Long entityId
    );

    List<AuditLog> findByActorIdOrderByCreatedAtDesc(
            Long actorId
    );
}
