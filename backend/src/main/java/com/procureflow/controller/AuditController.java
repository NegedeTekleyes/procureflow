
package com.procureflow.controller;

import com.procureflow.entites.User;
import com.procureflow.enums.AuditAction;
import com.procureflow.enums.AuditEntityType;
import com.procureflow.service.AuditService;
import com.procureflow.service.PurchaseRequestService;
import com.procureflow.service.UserService;
import com.procureflow.web.dto.AuditLogResponse;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final AuditService auditService;
    private final PurchaseRequestService purchaseRequestService;
    private final UserService userService;

    public AuditController(
            AuditService auditService,
            PurchaseRequestService purchaseRequestService,
            UserService userService
    ) {
        this.auditService = auditService;
        this.purchaseRequestService = purchaseRequestService;
        this.userService = userService;
    }

    /**
     * Retrieves all audit logs with optional filters.
     * Accessible to ADMIN users only (enforced by SecurityConfig).
     */
    @GetMapping("/audit-logs")
    public ResponseEntity<Page<AuditLogResponse>> getAllAuditLogs(

            @RequestParam(required = false)
            AuditEntityType entityType,

            @RequestParam(required = false)
            AuditAction action,

            @RequestParam(required = false)
            Long actorId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant to,

            @ParameterObject
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable

    ) {

        Page<AuditLogResponse> auditLogs =
                auditService.getAllAuditLogs(
                        entityType,
                        action,
                        actorId,
                        from,
                        to,
                        pageable
                );

        return ResponseEntity.ok(auditLogs);
    }

    /**
     * Retrieves the history of a specific purchase request.
     */
    @GetMapping("/purchase-requests/{id}/history")
    public ResponseEntity<List<AuditLogResponse>> getPurchaseRequestHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {

        User actor = getActor(jwt);

        // Verify that the logged-in user can view this purchase request.
        purchaseRequestService.getById(id, actor.getId());

        List<AuditLogResponse> history =
                auditService.getEntityHistory(
                        AuditEntityType.PURCHASE_REQUEST,
                        id
                );

        return ResponseEntity.ok(history);
    }

    private User getActor(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return userService.getById(userId);
    }
}
