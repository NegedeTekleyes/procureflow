package com.procureflow.web.dto;

import com.procureflow.enums.AuditAction;
import com.procureflow.enums.AuditEntityType;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        AuditEntityType entityType,
        Long entityId,
        AuditAction action,
        String fromStatus,
        String toStatus,
        Long actorId,
        String actorName,
        String comment,
        String details,
        Instant createdAt
) {}