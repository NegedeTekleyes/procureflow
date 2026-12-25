
package com.procureflow.service;

import com.procureflow.enums.AuditAction;
import com.procureflow.enums.AuditEntityType;
import com.procureflow.entites.AuditLog;
import com.procureflow.entites.User;
import com.procureflow.repository.AuditLogRepository;
import com.procureflow.web.dto.AuditLogResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Records an audit event.
     */
    @Transactional
    public void record(
            AuditEntityType entityType,
            Long entityId,
            AuditAction action,
            String fromStatus,
            String toStatus,
            User actor,
            String comment,
            String details
    ) {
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

    /**
     * Retrieves all audit events with optional filters and pagination.
     */
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAllAuditLogs(
            AuditEntityType entityType,
            AuditAction action,
            Long actorId,
            Instant from,
            Instant to,
            Pageable pageable
    ) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "Start date must be before or equal to end date."
            );
        }

        Specification<AuditLog> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.conjunction();

        // Filter by affected entity type.
        if (entityType != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(root.get("entityType"), entityType)
            );
        }

        // Filter by audit action.
        if (action != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(root.get("action"), action)
            );
        }

        // Filter by the user who performed the action.
        if (actorId != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(
                                    root.get("actor").get("id"),
                                    actorId
                            )
            );
        }

        // Include records created at or after the start timestamp.
        if (from != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.greaterThanOrEqualTo(
                                    root.get("createdAt"),
                                    from
                            )
            );
        }

        // Include records created at or before the end timestamp.
        if (to != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.lessThanOrEqualTo(
                                    root.get("createdAt"),
                                    to
                            )
            );
        }

        return auditLogRepository
                .findAll(specification, pageable)
                .map(this::toResponse);
    }

    /**
     * Retrieves the history of a specific entity.
     */
    @Transactional(readOnly = true)
    public java.util.List<AuditLogResponse> getEntityHistory(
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

    /**
     * Retrieves the audit history of a specific user.
     */
    @Transactional(readOnly = true)
    public java.util.List<AuditLogResponse> getActorHistory(Long actorId) {
        return auditLogRepository
                .findByActorIdOrderByCreatedAtDesc(actorId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Converts an audit entity into its API response.
     */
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
