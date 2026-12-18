
package com.procureflow.service;

import com.procureflow.common.config.AppProperties;
import com.procureflow.common.exception.*;
import com.procureflow.entites.PurchaseRequest;
import com.procureflow.entites.RefreshToken;
import com.procureflow.entites.User;
import com.procureflow.enums.AuditAction;
import com.procureflow.enums.AuditEntityType;
import com.procureflow.enums.RequestStatus;
import com.procureflow.enums.Role;
import com.procureflow.repository.PurchaseRequestRepository;
import com.procureflow.repository.RefreshTokenRepository;
import com.procureflow.utils.TransitionRules;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class RefreshTokenFamilyService {

    private final RefreshTokenRepository refreshTokenRepository;

    public RefreshTokenFamilyService(
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeTokenFamily(UUID familyId) {

        List<RefreshToken> activeTokens =
                refreshTokenRepository
                        .findAllByFamilyIdAndRevokedAtIsNull(familyId);

        Instant now = Instant.now();

        for (RefreshToken token : activeTokens) {
            token.setRevokedAt(now);
        }

        refreshTokenRepository.saveAll(activeTokens);
    }

    @Service
    public static class WorkflowService {

        private final PurchaseRequestRepository purchaseRequestRepository;
        private final UserService userService;
        private final AuditService auditService;
        private final TransitionRules transitionRules;
        private final BudgetService budgetService;
        private final AppProperties appProperties;

        public WorkflowService(
                PurchaseRequestRepository purchaseRequestRepository,
                UserService userService,
                AuditService auditService,
                TransitionRules transitionRules,
                BudgetService budgetService,
                AppProperties appProperties) {

            this.purchaseRequestRepository = purchaseRequestRepository;
            this.userService = userService;
            this.auditService = auditService;
            this.transitionRules = transitionRules;
            this.budgetService = budgetService;
            this.appProperties = appProperties;
        }

        @Transactional
        public PurchaseRequest submit(Long requestId, Long actorId) {

            // 1. Find the purchase request
            PurchaseRequest request = purchaseRequestRepository
                    .findByIdForUpdate(requestId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Purchase request not found"
                            )
                    );

            // 2. Find the user submitting the request
            User actor = userService.getById(actorId);

            // 3. Ensure the user is active and owns the request
            if (!Boolean.TRUE.equals(actor.getEnabled())
                    || !Objects.equals(
                    request.getRequester().getId(),
                    actor.getId())) {

                throw new ResourceNotFoundException(
                        "Purchase request not found."
                );
            }

            // 4. Check whether DRAFT -> SUBMITTED is allowed
            transitionRules.requireTransition(
                    request.getStatus(),
                    RequestStatus.SUBMITTED
            );

            // 5. Ensure the request has at least one line item
            if (request.getLineItems() == null
                    || request.getLineItems().isEmpty()) {

                throw new BusinessRuleException(
                        "A purchase request must have at least one line item."
                );
            }

            // 6. Ensure the total amount is greater than zero
            if (request.getTotalAmount() == null
                    || request.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {

                throw new BusinessRuleException(
                        "Purchase request total must be greater than zero."
                );
            }

            // 7. Remember the previous status
            RequestStatus previousStatus = request.getStatus();

            // 8. Update the request
            request.setStatus(RequestStatus.SUBMITTED);
            request.setSubmittedAt(Instant.now());

            // 9. Record the submission in the audit log
            auditService.record(
                    AuditEntityType.PURCHASE_REQUEST,
                    request.getId(),
                    AuditAction.SUBMIT,
                    previousStatus.name(),
                    RequestStatus.SUBMITTED.name(),
                    actor,
                    "Purchase request submitted for approval.",
                    null
            );

            // 10. Save and return
            return purchaseRequestRepository.save(request);
        }

        @Transactional
        public PurchaseRequest approve(
                Long requestId,
                Long actorId,
                String comment
        ) {

            // 1. Lock the request to prevent concurrent approvals.
            PurchaseRequest request = purchaseRequestRepository
                    .findByIdForUpdate(requestId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Purchase request not found"
                            )
                    );

            // 2. Load the user performing the approval.
            User actor = userService.getById(actorId);

            // Validate optional approval comment.
            if (comment != null && comment.length() > 500) {
                throw new ServiceValidationException(
                        "Approval comment must not exceed 500 characters",
                        "PF-COM-400-VALIDATION",
                        "comment"
                );
            }
            if (!Boolean.TRUE.equals(actor.getEnabled())) {
                throw new ForbiddenException(
                        "Inactive users cannot approve requests"
                );
            }
                RequestStatus currentStatus = request.getStatus();

            if (currentStatus != RequestStatus.SUBMITTED
                    && currentStatus != RequestStatus.PENDING_FINANCE) {

                throw new ConflictException(
                        "Purchase request cannot be approved from status: "
                                + currentStatus
                );
            }
                // 3. Prevent the requester from approving their own request.
                if (request.getRequester().getId().equals(actorId)) {
                    throw new ForbiddenException(
                            "You cannot approve your own purchase request"
                    );
                }

            // 4. Hide requests belonging to another department from managers.
            if (currentStatus == RequestStatus.SUBMITTED
                    && actor.getRole() == Role.MANAGER
                    && (actor.getDepartment() == null
                    || !actor.getDepartment().getId()
                    .equals(request.getDepartment().getId()))) {

                throw new ResourceNotFoundException(
                        "Purchase request not found"
                );
            }
                // 4. Determine which approval path is allowed.
                boolean managerApproval =
                        currentStatus == RequestStatus.SUBMITTED
                                && actor.getRole() == Role.MANAGER
                                && actor.getDepartment() != null
                                && actor.getDepartment().getId()
                                .equals(request.getDepartment().getId());

                boolean financeApproval =
                        currentStatus == RequestStatus.PENDING_FINANCE
                                && actor.getRole() == Role.FINANCE;

                if (!managerApproval && !financeApproval) {
                    throw new ForbiddenException(
                            "You are not authorized to approve this request"
                    );
                }

                BigDecimal totalAmount = request.getTotalAmount();

                // 6. Manager approval above the threshold requires Finance.
                if (managerApproval
                        && totalAmount.compareTo(
                        appProperties.getFinance().getThreshold()
                ) > 0) {

                    transitionRules.requireTransition(
                            currentStatus,
                            RequestStatus.PENDING_FINANCE
                    );
                    request.setStatus(RequestStatus.PENDING_FINANCE);

                    auditService.record(
                            AuditEntityType.PURCHASE_REQUEST,
                            request.getId(),
                            AuditAction.MANAGER_APPROVE,
                            currentStatus.name(),
                            RequestStatus.PENDING_FINANCE.name(),
                            actor,
                            comment,
                            null
                    );

                    return purchaseRequestRepository.save(request);
                }
            // Validate the state transition.
            transitionRules.requireTransition(
                    currentStatus,
                    RequestStatus.ORDERED
            );

                // 7. Final approval: deduct the department's budget.
                int fiscalYear = Year.now(ZoneOffset.UTC).getValue();

                budgetService.deduct(
                        request.getDepartment().getId(),
                        fiscalYear,
                        totalAmount,
                        actor
                );

                // 8. Move the request to ORDERED.
                request.setStatus(RequestStatus.ORDERED);

                AuditAction approvalAction = managerApproval
                        ? AuditAction.MANAGER_APPROVE
                        : AuditAction.FINANCE_APPROVE;

                auditService.record(
                        AuditEntityType.PURCHASE_REQUEST,
                        request.getId(),
                        approvalAction,
                        currentStatus.name(),
                        RequestStatus.ORDERED.name(),
                        actor,
                        comment,
                        null
                );

                return purchaseRequestRepository.save(request);
            }


        @Transactional
        public PurchaseRequest reject(
                Long requestId,
                Long actorId,
                String comment
        ) {

            // 1. Lock the purchase request.
    //        Imagine two operations attempt to submit and cancel the same request at nearly the same time.
    //        The database lock makes them wait for each other instead of allowing both to work with an outdated request status.
            PurchaseRequest request = purchaseRequestRepository
                    .findByIdForUpdate(requestId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Purchase request not found"
                            )
                    );

            // 2. Load the user performing the rejection.
            User actor = userService.getById(actorId);

            if (!Boolean.TRUE.equals(actor.getEnabled())){
                throw new ForbiddenException(
                        "Inactive users cannot reject requests"
                );
            }

            // 3. Validate the rejection comment.
            if (comment == null
                    || comment.trim().length() < 5
                    || comment.trim().length() > 500) {

                throw new ServiceValidationException(
                        "Rejection comment must contain between 5 and 500 characters",
                        "PF-COM-400-VALIDATION",
                        "comment"
                );
            }

            RequestStatus currentStatus = request.getStatus();

            if (currentStatus != RequestStatus.SUBMITTED
                    && currentStatus != RequestStatus.PENDING_FINANCE) {

                throw new ConflictException(
                        "Purchase request cannot be rejected from status: "
                                + currentStatus
                );
            }
            // 4. Prevent self-rejection.
            if (request.getRequester().getId().equals(actorId)) {
                throw new ForbiddenException(
                        "You cannot reject your own purchase request"
                );
            }

            // 5. Hide requests belonging to another department from managers.
            if (currentStatus == RequestStatus.SUBMITTED
                    && actor.getRole() == Role.MANAGER
                    && (actor.getDepartment() == null
                    || !actor.getDepartment().getId()
                    .equals(request.getDepartment().getId()))) {

                throw new ResourceNotFoundException(
                        "Purchase request not found"
                );
            }

            // 5. Check manager or finance authorization.
            boolean managerRejection =
                    currentStatus == RequestStatus.SUBMITTED
                            && actor.getRole() == Role.MANAGER
                            && actor.getDepartment() != null
                            && actor.getDepartment().getId()
                            .equals(request.getDepartment().getId());

            boolean financeRejection =
                    currentStatus == RequestStatus.PENDING_FINANCE
                            && actor.getRole() == Role.FINANCE;

            if (!managerRejection && !financeRejection) {
                throw new ForbiddenException(
                        "You are not authorized to reject this request"
                );
            }

            // 6. Validate the transition.
            transitionRules.requireTransition(
                    currentStatus,
                    RequestStatus.REJECTED
            );

            // 7. Update the request.
            request.setStatus(RequestStatus.REJECTED);
            request.setRejectionReason(comment.trim());

            // 8. Record the rejection.
            auditService.record(
                    AuditEntityType.PURCHASE_REQUEST,
                    request.getId(),
                    AuditAction.REJECT,
                    currentStatus.name(),
                    RequestStatus.REJECTED.name(),
                    actor,
                    comment.trim(),
                    null
            );

            return purchaseRequestRepository.save(request);
        }

        @Transactional(readOnly = true)
        public Page<PurchaseRequest> getApprovalQueue(
                Long actorId,
                Pageable pageable
        ) {

            // 1. Identify the user requesting the queue.
            User actor = userService.getById(actorId);

            // 2. Check whether the user is active.
            if (!Boolean.TRUE.equals(actor.getEnabled())) {
                throw new ForbiddenException(
                        "Inactive users cannot access the approval queue"
                );

            }
            if (pageable == null || pageable.isUnpaged()) {
                pageable = PageRequest.of(0, 20);
            } else {
                pageable = PageRequest.of(
                        pageable.getPageNumber(),
                        Math.min(pageable.getPageSize(), 100)
                );
            }
            // 3. Return the manager's department queue.
            if (actor.getRole() == Role.MANAGER) {

                if (actor.getDepartment() == null) {
                    throw new ForbiddenException(
                            "Manager must belong to a department"
                    );
                }

                return purchaseRequestRepository.findManagerApprovalQueue(
                        actor.getDepartment().getId(),
                        actorId,
                        pageable
                );
            }

            // 4. Return the finance approval queue.
            if (actor.getRole() == Role.FINANCE) {

                return purchaseRequestRepository
                        .findFinanceApprovalQueue(pageable);
            }

            // 5. Other roles cannot access approval queues.
            throw new ForbiddenException(
                    "You are not authorized to access the approval queue"
            );
        }

    }
}
