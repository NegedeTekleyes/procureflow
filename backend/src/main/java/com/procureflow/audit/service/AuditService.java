package com.procureflow.audit.service;

import com.procureflow.audit.domain.AuditAction;
import com.procureflow.audit.domain.AuditEntityType;
import com.procureflow.audit.domain.AuditLog;
import com.procureflow.audit.repository.AuditLogRepository;
import com.procureflow.org.domain.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
