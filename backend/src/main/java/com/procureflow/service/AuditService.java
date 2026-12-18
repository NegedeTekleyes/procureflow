package com.procureflow.service;

import com.procureflow.enums.AuditAction;
import com.procureflow.enums.AuditEntityType;
import com.procureflow.entites.AuditLog;
import com.procureflow.repository.AuditLogRepository;
import com.procureflow.entites.User;
import com.procureflow.web.dto.AuditLogResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    public AuditService(AuditLogRepository auditLogRepository){
        this.auditLogRepository = auditLogRepository;
    }
    @Transactional
    public void  record(
            AuditEntityType entityType,
            Long entityId,
            AuditAction action,
            String fromStatus,
            String toStatus,
            User actor,
            String comment,
            String details
    ){
        AuditLog auditLog = new AuditLog();

        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setAction(action);
        auditLog.setFromStatus(fromStatus);
        auditLog.setToStatus(toStatus);
        auditLog.setActor(actor);
        auditLog.setComment(comment);
        auditLog.setDetails(details);

        auditLogRepository.save(auditLog);
    }
    @Transactional(readOnly = true)
    public List<AuditLogResponse> getEntityHistory(
            AuditEntityType entityType,
            Long entityId
    ) {
        return auditLogRepository
                .findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
                        entityType,
                        entityId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getActorHistory(Long actorId) {
        return auditLogRepository
                .findByActorIdOrderByCreatedAtDesc(actorId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getEntityType(),
                log.getEntityId(),
                log.getAction(),
                log.getFromStatus(),
                log.getToStatus(),
                log.getActor().getId(),
                log.getActor().getFullName(),
                log.getComment(),
                log.getDetails(),
                log.getCreatedAt()
        );
    }
}
