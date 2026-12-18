package com.procureflow.controller;

import com.procureflow.entites.User;
import com.procureflow.enums.AuditEntityType;
import com.procureflow.service.AuditService;
import com.procureflow.service.PurchaseRequestService;
import com.procureflow.service.UserService;
import com.procureflow.web.dto.AuditLogResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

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

    // GET PURCHASE REQUEST HISTORY
    @GetMapping("/purchase-requests/{id}/history")
    public ResponseEntity<List<AuditLogResponse>> getPurchaseRequestHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {

        // 1. Identify the logged-in user.
        User actor = getActor(jwt);

        // 2. Verify that the user can view this purchase request.
        purchaseRequestService.getById(id, actor.getId());

        // 3. Retrieve the audit history.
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