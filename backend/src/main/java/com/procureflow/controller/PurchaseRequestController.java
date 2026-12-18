package com.procureflow.controller;

import com.procureflow.entites.User;
import com.procureflow.service.UserService;
import com.procureflow.enums.RequestStatus;
import com.procureflow.dtos.LineItemInput;
import com.procureflow.service.PurchaseRequestService;
import com.procureflow.web.dto.CreatePurchaseRequest;
import com.procureflow.web.dto.AddLineItemRequest;
import com.procureflow.web.dto.EditPurchaseRequest;
import com.procureflow.web.dto.PurchaseRequestResponse;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/purchase-requests")
public class PurchaseRequestController {

    private final PurchaseRequestService purchaseRequestService;
    private final UserService userService;

    public PurchaseRequestController(
            PurchaseRequestService purchaseRequestService,
            UserService userService
    ) {
        this.purchaseRequestService = purchaseRequestService;
        this.userService = userService;
    }

    // CREATE DRAFT
    @PostMapping
    public ResponseEntity<PurchaseRequestResponse> createDraft(
            @Valid @RequestBody CreatePurchaseRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        PurchaseRequestResponse created =
                purchaseRequestService.createDraft(
                        actor.getId(),
                        request.title(),
                        request.justification()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ADD LINE ITEM
    @PostMapping("/{id}/items")
    public ResponseEntity<PurchaseRequestResponse> addLineItem(
            @PathVariable Long id,
            @Valid @RequestBody AddLineItemRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        PurchaseRequestResponse updated =
                purchaseRequestService.addLineItem(
                        id,
                        actor.getId(),
                        request.description(),
                        request.quantity(),
                        request.unitCost()
                );

        return ResponseEntity.ok(updated);
    }

    // EDIT DRAFT
    @PutMapping("/{id}/draft")
    public ResponseEntity<PurchaseRequestResponse> editDraft(
            @PathVariable Long id,
            @Valid @RequestBody EditPurchaseRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        List<LineItemInput> items = request.items()
                .stream()
                .map(item -> new LineItemInput(
                        item.description(),
                        item.quantity(),
                        item.unitCost()
                ))
                .toList();

        PurchaseRequestResponse updated =
                purchaseRequestService.editDraft(
                        id,
                        actor.getId(),
                        request.expectedVersion(),
                        request.title(),
                        request.justification(),
                        items
                );

        return ResponseEntity.ok(updated);
    }

    // GET ONE REQUEST
    @GetMapping("/{id}")
    public ResponseEntity<PurchaseRequestResponse> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        PurchaseRequestResponse request =
                purchaseRequestService.getById(id, actor.getId());

        return ResponseEntity.ok(request);
    }

    // GET VISIBLE REQUESTS
    @GetMapping
    public ResponseEntity<Page<PurchaseRequestResponse>> getRequests(
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) String search,
           @ParameterObject Pageable pageable,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        Page<PurchaseRequestResponse> requests =
                purchaseRequestService.getVisibleRequests(
                        actor.getId(),
                        status,
                        search,
                        pageable
                );

        return ResponseEntity.ok(requests);
    }


    @PostMapping("/{id}/submit")
    public  ResponseEntity<PurchaseRequestResponse> submitRequest(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt){
        User actor = getActor(jwt);
        PurchaseRequestResponse submitted = purchaseRequestService.submitRequest(id, actor.getId());
        return  ResponseEntity.ok(submitted);
    }

    @PostMapping("/{id}/manager-approve")
    public ResponseEntity<PurchaseRequestResponse> managerApprove(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        PurchaseRequestResponse approved =
                purchaseRequestService.managerApprove(id, actor.getId());

        return ResponseEntity.ok(approved);
    }
    // CANCEL REQUEST
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<PurchaseRequestResponse> cancelRequest(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        User actor = getActor(jwt);

        PurchaseRequestResponse cancelled =
                purchaseRequestService.cancelRequest(
                        id,
                        actor.getId()
                );

        return ResponseEntity.ok(cancelled);
    }

    private User getActor(Jwt jwt) {
        // Use the same email lookup method used in your BudgetController.
        Long userId = Long.valueOf(jwt.getSubject());
        return userService.getById(userId);
    }
}