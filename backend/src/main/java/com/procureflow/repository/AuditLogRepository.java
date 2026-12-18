package com.procureflow.repository;

import com.procureflow.enums.AuditEntityType;
import com.procureflow.entites.AuditLog;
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
