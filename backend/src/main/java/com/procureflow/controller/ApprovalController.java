
package com.procureflow.controller;

import com.procureflow.entites.User;
import com.procureflow.service.UserService;
import com.procureflow.service.PurchaseRequestService;
import com.procureflow.web.dto.PurchaseRequestResponse;
import com.procureflow.web.dto.RejectPurchaseRequest;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/approvals")
public class ApprovalController {

    private final PurchaseRequestService purchaseRequestService;
    private final UserService userService;

    public ApprovalController(
            PurchaseRequestService purchaseRequestService,
            UserService userService
    ) {
        this.purchaseRequestService = purchaseRequestService;
        this.userService = userService;
    }

    // MANAGER APPROVAL QUEUE
    @GetMapping("/manager/queue")
    public ResponseEntity<Page<PurchaseRequestResponse>> getManagerApprovalQueue(
            @ParameterObject Pageable pageable,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        Page<PurchaseRequestResponse> requests =
                purchaseRequestService.getManagerApprovalQueue(
                        actor.getId(),
                        pageable
                );

        return ResponseEntity.ok(requests);
    }

    private User getActor(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return userService.getById(userId);
    }
    @GetMapping("/finance/queue")
    public Page<PurchaseRequestResponse> getFinanceApprovalQueue(
            @AuthenticationPrincipal Jwt jwt,
            Pageable pageable
    ) {
        User financeUser = getActor(jwt);

        return purchaseRequestService.getFinanceApprovalQueue(pageable);
    }
    @PostMapping("/finance/{requestId}/approve")
    public PurchaseRequestResponse financeApprove(
            @PathVariable Long requestId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User financeUser = getActor(jwt);

        return purchaseRequestService.financeApprove(
                requestId,
                financeUser.getId()
        );
    }

    @PostMapping("/manager/{requestId}/reject")
    public PurchaseRequestResponse managerReject(
            @PathVariable Long requestId,
            @Valid @RequestBody RejectPurchaseRequest body,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User manager = getActor(jwt);

        return purchaseRequestService.managerReject(
                requestId,
                manager.getId(),
                body.comment()
        );
    }

    @PostMapping("/finance/{requestId}/reject")
    public PurchaseRequestResponse financeReject(
            @PathVariable Long requestId,
            @Valid @RequestBody RejectPurchaseRequest body,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User financeUser = getActor(jwt);

        return purchaseRequestService.financeReject(
                requestId,
                financeUser.getId(),
                body.comment()
        );
    }
}
