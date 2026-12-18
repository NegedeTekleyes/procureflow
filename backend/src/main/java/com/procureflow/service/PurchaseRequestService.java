package com.procureflow.service;

import com.procureflow.dtos.LineItemInput;
import com.procureflow.enums.AuditAction;
import com.procureflow.enums.AuditEntityType;
import com.procureflow.common.exception.BusinessRuleException;
import com.procureflow.common.exception.ConflictException;
import com.procureflow.common.exception.ResourceNotFoundException;
import com.procureflow.enums.Role;
import com.procureflow.entites.User;
import com.procureflow.entites.LineItem;
import com.procureflow.web.dto.PurchaseRequestResponse;
import com.procureflow.entites.PurchaseRequest;
import com.procureflow.enums.RequestStatus;
import com.procureflow.repository.PurchaseRequestRepository;
import com.procureflow.web.mapper.PurchaseRequestMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PurchaseRequestService {

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final UserService userService;
    private final AuditService auditService;
    private final RequestAccessPolicy requestAccessPolicy;
    private  final BudgetService budgetService;
    private final  BigDecimal financeThreshold;
    public PurchaseRequestService(
            PurchaseRequestRepository purchaseRequestRepository,
            UserService userService,
            AuditService auditService,
            RequestAccessPolicy requestAccessPolicy,
            BudgetService budgetService,
            @Value("${procureflow.finance.threshold}") BigDecimal financeThreshold
    ) {
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.userService = userService;
        this.auditService = auditService;
        this.requestAccessPolicy = requestAccessPolicy;
        this.budgetService = budgetService;
        this.financeThreshold = financeThreshold;
    }

    @Transactional
    public PurchaseRequestResponse  createDraft(
            Long requesterId,
            String title,
            String justification
    ) {
        User requester = userService.getById(requesterId);

        if (requester.getRole() != Role.EMPLOYEE
                && requester.getRole() != Role.MANAGER) {
            throw new BusinessRuleException(
                    "Only employees and managers can create requests."
            );
        }

        if (requester.getDepartment() == null) {
            throw new BusinessRuleException(
                    "The requester must belong to a department."
            );
        }

        Long sequence = purchaseRequestRepository
                .nextRequestNumberSequence();

        String requestNumber = String.format(
                "PR-%d-%06d",
                java.time.Year.now().getValue(),
                sequence
        );

        PurchaseRequest request = new PurchaseRequest();

        request.setRequestNumber(requestNumber);
        request.setRequester(requester);
        request.setDepartment(requester.getDepartment());
        request.setTitle(title);
        request.setJustification(justification);
        request.setStatus(RequestStatus.DRAFT);
        request.setTotalAmount(java.math.BigDecimal.ZERO);

        PurchaseRequest savedRequest =
                purchaseRequestRepository.save(request);

        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                savedRequest.getId(),
                AuditAction.CREATE,
                null,
                RequestStatus.DRAFT.name(),
                requester,
                "Purchase request created",
                null
        );

        PurchaseRequest flushedRequest =
                purchaseRequestRepository.saveAndFlush(savedRequest);

        return PurchaseRequestMapper.toResponse(flushedRequest);
    }

    @Transactional
    public PurchaseRequestResponse  addLineItem(
            Long requestId,
            Long requesterId,
            String description,
            Integer quantity,
            BigDecimal unitCost
    ) {
        PurchaseRequest request = purchaseRequestRepository
                .findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase request not found."
                ));

        User requester = userService.getById(requesterId);

        if (!requestAccessPolicy.canEdit(requester, request)) {
            throw new ResourceNotFoundException(
                    "Purchase request not found."
            );
        }

        if (request.getLineItems().size() >= 50) {
            throw new BusinessRuleException(
                    "A request cannot contain more than 50 line items."
            );
        }

        if (description == null || description.isBlank()
                || description.length() > 300) {
            throw new BusinessRuleException(
                    "Description must contain between 1 and 300 characters."
            );
        }

        if (quantity == null || quantity < 1 || quantity > 100000) {
            throw new BusinessRuleException(
                    "Quantity must be between 1 and 100000."
            );
        }

        if (unitCost == null
                || unitCost.compareTo(BigDecimal.ZERO) < 0
                || unitCost.compareTo(new BigDecimal("9999999.99")) > 0
                || unitCost.scale() > 2) {
            throw new BusinessRuleException(
                    "Unit cost must be between 0 and 9999999.99 with at most 2 decimal places."
            );
        }

        BigDecimal lineTotal = unitCost.multiply(
                BigDecimal.valueOf(quantity)
        );

        LineItem item = new LineItem();
        item.setDescription(description);
        item.setQuantity(quantity);
        item.setUnitCost(unitCost);
        item.setLineTotal(lineTotal);

        request.addLineItem(item);

        BigDecimal totalAmount = request.getLineItems()
                .stream()
                .map(LineItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalAmount.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new BusinessRuleException(
                    "Request total exceeds the allowed maximum."
            );
        }

        request.setTotalAmount(totalAmount);
        PurchaseRequest savedRequest = purchaseRequestRepository.saveAndFlush(request);
        return PurchaseRequestMapper.toResponse(savedRequest);
    }


    @Transactional
    public PurchaseRequestResponse editDraft(
            Long requestId,
            Long requesterId,
            Long expectedVersion,
            String title,
            String justification,
            List<LineItemInput> items
    ) {
        // 1. Find the request
        PurchaseRequest request = purchaseRequestRepository
                .findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase request not found."
                ));

        // 2. Find the user
        User requester = userService.getById(requesterId);

        // 3. Check ownership and DRAFT status
        if (!requestAccessPolicy.canEdit(requester, request)) {
            throw new ResourceNotFoundException(
                    "Purchase request not found."
            );
        }

        // 4. Check the version
        if (expectedVersion == null
                || !expectedVersion.equals(request.getVersion())) {
            throw new ConflictException(
                    "This request has changed. Refresh it before editing."
            );
        }

        // 5. Validate basic request information
        if (title == null || title.isBlank()) {
            throw new BusinessRuleException("Title is required.");
        }

        if (justification == null || justification.isBlank()) {
            throw new BusinessRuleException("Justification is required.");
        }

        if (items == null || items.size() > 50) {
            throw new BusinessRuleException(
                    "A request must contain between 0 and 50 line items."
            );
        }

        // 6. Remove existing line items
        for (LineItem oldItem :
                new ArrayList<>(request.getLineItems())) {
            request.removeLineItem(oldItem);
        }

        // 7. Create and add the new line items
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (LineItemInput input : items) {

            if (input.description() == null
                    || input.description().isBlank()
                    || input.description().length() > 300) {
                throw new BusinessRuleException(
                        "Each description must contain between 1 and 300 characters."
                );
            }

            if (input.quantity() == null
                    || input.quantity() < 1
                    || input.quantity() > 100000) {
                throw new BusinessRuleException(
                        "Quantity must be between 1 and 100000."
                );
            }

            BigDecimal unitCost = input.unitCost();

            if (unitCost == null
                    || unitCost.compareTo(BigDecimal.ZERO) < 0
                    || unitCost.compareTo(new BigDecimal("9999999.99")) > 0
                    || unitCost.scale() > 2) {
                throw new BusinessRuleException(
                        "Unit cost must be between 0 and 9999999.99 with at most 2 decimal places."
                );
            }

            BigDecimal lineTotal = unitCost.multiply(
                    BigDecimal.valueOf(input.quantity())
            );

            LineItem newItem = new LineItem();
            newItem.setDescription(input.description().trim());
            newItem.setQuantity(input.quantity());
            newItem.setUnitCost(unitCost);
            newItem.setLineTotal(lineTotal);

            request.addLineItem(newItem);

            totalAmount = totalAmount.add(lineTotal);
        }

        // 8. Validate the overall request total
        if (totalAmount.compareTo(
                new BigDecimal("9999999999.99")) > 0) {
            throw new BusinessRuleException(
                    "Request total exceeds the allowed maximum."
            );
        }

        // 9. Update the request
        request.setTitle(title.trim());
        request.setJustification(justification.trim());
        request.setTotalAmount(totalAmount);

        // 10. Save and audit
        PurchaseRequest updatedRequest =
                purchaseRequestRepository.save(request);

        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                updatedRequest.getId(),
                AuditAction.UPDATE,
                RequestStatus.DRAFT.name(),
                RequestStatus.DRAFT.name(),
                requester,
                "Purchase request draft updated",
                null
        );
        PurchaseRequest savedRequest = purchaseRequestRepository.saveAndFlush(updatedRequest);
        return PurchaseRequestMapper.toResponse(savedRequest);
    }


    @Transactional(readOnly = true)
    public PurchaseRequestResponse getById(
            Long requestId,
            Long requesterId
    ) {
        // Find the purchase request
        PurchaseRequest request = purchaseRequestRepository
                .findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase request not found."
                ));

        // Find the user requesting access
        User requester = userService.getById(requesterId);

        // Check whether this user can view this request
        if (!requestAccessPolicy.canView(requester, request)) {
            throw new ResourceNotFoundException(
                    "Purchase request not found."
            );
        }
        return PurchaseRequestMapper.toResponse(request);
    }


    @Transactional(readOnly = true)
    public Page<PurchaseRequestResponse> getVisibleRequests(
            Long requesterId,
            RequestStatus status,
            String search,
            Pageable pageable
    ) {
        User requester = userService.getById(requesterId);

        if (!Boolean.TRUE.equals(requester.getEnabled())
                || requester.getRole() == null) {
            throw new ResourceNotFoundException(
                    "Purchase requests not found."
            );
        }

        Role role = requester.getRole();

        boolean canViewDepartmentRequests =
                role == Role.MANAGER;

        boolean canViewAllRequests =
                role == Role.FINANCE || role == Role.ADMIN;

        Long departmentId = requester.getDepartment() != null
                ? requester.getDepartment().getId()
                : null;

        String normalizedSearch =
                search == null || search.isBlank()
                        ? null
                        : search.trim();
        Pageable safePageable = normalizePageable(pageable);
        Page<PurchaseRequest> requests =
                purchaseRequestRepository.findVisibleRequests(
                        requester.getId(),
                        departmentId,
                        canViewDepartmentRequests,
                        canViewAllRequests,
                        status,
                        normalizedSearch,
                        safePageable
                );

        return requests.map(PurchaseRequestMapper::toResponse);
    }
    private Pageable normalizePageable(Pageable pageable) {
        if (pageable == null) {
            throw new BusinessRuleException(
                    "Pagination information is required."
            );
        }
        if (pageable.getPageSize() > 100) {
            throw new BusinessRuleException(
                    "Page size cannot exceed 100."
            );
        }

        Map<String, String> allowedSortFields = Map.of(
                "number", "requestNumber",
                "title", "title",
                "status", "status",
                "total", "totalAmount",
                "created", "createdAt",
                "createdAt", "createdAt"  // This keeps the helper compatible with the API’s documented createdAt,desc sort format.
        );

        List<Sort.Order> orders = new ArrayList<>();

        if (pageable.getSort().isUnsorted()) {

            orders.add(Sort.Order.desc("createdAt"));

        } else {

            for (Sort.Order order : pageable.getSort()) {

                String entityField = allowedSortFields.get(
                        order.getProperty()
                );

                if (entityField == null) {
                    throw new BusinessRuleException(
                            "Unsupported purchase request sort field: "
                                    + order.getProperty()
                    );
                }

                orders.add(new Sort.Order(
                        order.getDirection(),
                        entityField
                ));
            }
        }

        // Add a stable tie-breaker for consistent pagination.
        orders.add(Sort.Order.desc("id"));

        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(orders)
        );
    }

    @Transactional
    public PurchaseRequestResponse submitRequest(
            Long requestId,
            Long requesterId
    ) {

        // 1. Lock and retrieve the purchase request
        PurchaseRequest request = purchaseRequestRepository
                .findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase request not found."
                ));

        // 2. Retrieve the user submitting the request
        User requester = userService.getById(requesterId);

        // 3. Verify ownership, active status and DRAFT status
        if (!requestAccessPolicy.canEdit(requester, request)) {
            throw new ResourceNotFoundException(
                    "Purchase request not found."
            );
        }

        // 4. A request must contain at least one line item
        if (request.getLineItems() == null
                || request.getLineItems().isEmpty()) {
            throw new BusinessRuleException(
                    "A purchase request must contain at least one line item."
            );
        }

        // 5. Recalculate the total from the line items
        BigDecimal calculatedTotal = request.getLineItems()
                .stream()
                .map(LineItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 6. The total must be greater than zero
        if (calculatedTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException(
                    "Purchase request total must be greater than zero."
            );
        }

        // 7. Update the total and submission information
        request.setTotalAmount(calculatedTotal);
        request.setStatus(RequestStatus.SUBMITTED);
        request.setSubmittedAt(Instant.now());

        // 8. Save the request
        PurchaseRequest savedRequest =
                purchaseRequestRepository.saveAndFlush(request);

        // 9. Record the submission in the audit log
        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                savedRequest.getId(),
                AuditAction.SUBMIT,
                RequestStatus.DRAFT.name(),
                RequestStatus.SUBMITTED.name(),
                requester,
                "Purchase request submitted for manager approval.",
                null
        );

        // 10. Return the response DTO
        return PurchaseRequestMapper.toResponse(savedRequest);
    }


    @Transactional
    public PurchaseRequestResponse managerApprove(
            Long requestId,
            Long managerId
    ) {
        // 1. Lock the request.
        PurchaseRequest request = purchaseRequestRepository
                .findByIdForUpdate(requestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Purchase request not found."
                        )
                );

        // 2. Load and validate the manager.
        User manager = userService.getById(managerId);

        if (!requestAccessPolicy.canManagerApprove(manager, request)) {
            throw new BusinessRuleException(
                    "You are not allowed to approve this purchase request."
            );
        }

        // 3. Remember the original status.
        RequestStatus previousStatus = request.getStatus();

        // 4. Decide whether Finance approval is required.
        if (request.getTotalAmount().compareTo(financeThreshold) > 0) {

            // Above threshold: Finance must approve next.
            request.setStatus(RequestStatus.PENDING_FINANCE);

        } else {

            // At or below threshold: manager performs final approval.
            Integer currentUtcYear =
                    Year.now(ZoneOffset.UTC).getValue();

            budgetService.deduct(
                    request.getDepartment().getId(),
                    currentUtcYear,
                    request.getTotalAmount(),
                    manager
            );

            request.setStatus(RequestStatus.ORDERED);
        }

        // 5. Save the request.
        PurchaseRequest savedRequest =
                purchaseRequestRepository.saveAndFlush(request);

        // 6. Record the manager approval.
        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                savedRequest.getId(),
                AuditAction.MANAGER_APPROVE,
                previousStatus.name(),
                savedRequest.getStatus().name(),
                manager,
                "Purchase request approved by department manager.",
                null
        );

        // 7. Return the response.
        return PurchaseRequestMapper.toResponse(savedRequest);
    }

    @Transactional(readOnly = true)
    public Page<PurchaseRequestResponse> getManagerApprovalQueue(
            Long managerId,
            Pageable pageable
    ) {
        // 1. Get the manager.
        User manager = userService.getById(managerId);

        // 2. Verify manager is active and has a department.
        if (manager.getEnabled() == null
                || !manager.getEnabled()
                || manager.getRole() != Role.MANAGER
                || manager.getDepartment() == null) {

            throw new BusinessRuleException(
                    "You are not authorized to access the manager approval queue."
            );
        }

        // 3. Get submitted requests from the manager's department.
        // The repository query excludes the manager's own requests.
        Page<PurchaseRequest> requests =
                purchaseRequestRepository.findManagerApprovalQueue(
                        manager.getDepartment().getId(),
                        manager.getId(),
                        pageable
                );

        // 4. Convert entities into response DTOs.
        return requests.map(PurchaseRequestMapper::toResponse);
    }


    @Transactional(readOnly = true)
    public Page<PurchaseRequestResponse> getFinanceApprovalQueue(
            Pageable pageable
    ) {

        Pageable pageRequest = PageRequest.of(pageable.getPageNumber(),
                pageable.getPageSize());
        return purchaseRequestRepository
                .findFinanceApprovalQueue(pageRequest)
                .map(PurchaseRequestMapper::toResponse);
    }

    @Transactional
    public PurchaseRequestResponse financeApprove(
            Long requestId,
            Long financeUserId
    ) {
        // 1. Lock the request first.
        PurchaseRequest request = purchaseRequestRepository
                .findByIdForUpdate(requestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Purchase request not found."
                        )
                );

        // 2. Load the Finance user.
        User financeUser = userService.getById(financeUserId);

        // 3. Verify Finance approval permission.
        if (!requestAccessPolicy.canFinanceApprove(financeUser, request)) {
            throw new BusinessRuleException(
                    "You are not allowed to approve this purchase request."
            );
        }

        // 4. Remember the previous status.
        RequestStatus previousStatus = request.getStatus();

        // 5. Get the current UTC fiscal year.
        Integer currentUtcYear = Year.now(ZoneOffset.UTC).getValue();

        // 6. Deduct the budget.
        // BudgetService also records the DEDUCT audit event.
        budgetService.deduct(
                request.getDepartment().getId(),
                currentUtcYear,
                request.getTotalAmount(),
                financeUser
        );

        // 7. Mark the request as ordered.
        request.setStatus(RequestStatus.ORDERED);

        PurchaseRequest savedRequest =
                purchaseRequestRepository.saveAndFlush(request);

        // 8. Record the Finance approval audit event.
        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                savedRequest.getId(),
                AuditAction.FINANCE_APPROVE,
                previousStatus.name(),
                RequestStatus.ORDERED.name(),
                financeUser,
                "Purchase request approved by Finance.",
                null
        );

        // 9. Return the response.
        return PurchaseRequestMapper.toResponse(savedRequest);
    }

    @Transactional
    public  PurchaseRequestResponse managerReject( Long requestId,
                                                   Long managerId,
                                                   String comment){
        // validate the rejection comment
        if(comment == null){
            throw  new BusinessRuleException("Rejection comment s required.");
        }
        String trimmedComment = comment.trim();

        if(trimmedComment.length() < 5 || trimmedComment.length() > 500){
            throw new BusinessRuleException("Rejection must be b/n 5 and 500 characters.");
        }
        // lock the request
        PurchaseRequest request = purchaseRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new BusinessRuleException("Purchase request not found"));

        // load the manager and validate
        User manager = userService.getById(managerId);

        // verify the permission
        if (!requestAccessPolicy.canManagerReject(manager, request)) {
            throw new BusinessRuleException(
                    "You are not allowed to reject this purchase request."
            );
        }

        // 3. Remember the original status.
        RequestStatus previousStatus = request.getStatus();

        // reject the request
        request.setStatus(RequestStatus.REJECTED);
        request.setRejectionReason(trimmedComment);


        // 5. Save the request.
        PurchaseRequest savedRequest =
                purchaseRequestRepository.saveAndFlush(request);

        // 6. Record the manager approval.
        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                savedRequest.getId(),
                AuditAction.REJECT,
                previousStatus.name(),
                RequestStatus.REJECTED.name(),
                manager,
                trimmedComment,
                null
        );

        // 7. Return the response.
        return PurchaseRequestMapper.toResponse(savedRequest);
    }
    @Transactional
    public PurchaseRequestResponse financeReject(
            Long requestId,
            Long financeUserId,
            String comment
    ) {
        // 1. Validate the rejection comment.
        if (comment == null) {
            throw new BusinessRuleException(
                    "Rejection comment is required."
            );
        }

        String trimmedComment = comment.trim();

        if (trimmedComment.length() < 5
                || trimmedComment.length() > 500) {
            throw new BusinessRuleException(
                    "Rejection comment must be between 5 and 500 characters."
            );
        }

        // 2. Lock the purchase request.
        PurchaseRequest request = purchaseRequestRepository
                .findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase request not found."
                ));

        // 3. Load the Finance user.
        User financeUser = userService.getById(financeUserId);

        // 4. Check Finance permissions.
        if (!requestAccessPolicy.canFinanceReject(financeUser, request)) {
            throw new BusinessRuleException(
                    "You are not allowed to reject this purchase request."
            );
        }

        // 5. Remember the previous status.
        RequestStatus previousStatus = request.getStatus();

        // 6. Reject the request.
        request.setStatus(RequestStatus.REJECTED);
        request.setRejectionReason(trimmedComment);

        // 7. Save the request.
        PurchaseRequest savedRequest =
                purchaseRequestRepository.saveAndFlush(request);

        // 8. Record the rejection.
        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                savedRequest.getId(),
                AuditAction.REJECT,
                previousStatus.name(),
                RequestStatus.REJECTED.name(),
                financeUser,
                trimmedComment,
                null
        );

        // 9. Return the response.
        return PurchaseRequestMapper.toResponse(savedRequest);
    }


    @Transactional
    public PurchaseRequestResponse cancelRequest(Long requestId, Long requesterId) {

        // 1. Find the purchase request
        PurchaseRequest request = purchaseRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Purchase request not found."));

        // 2. Find the user requesting cancellation
        User requester = userService.getById(requesterId);

        // 3. Confirm that the user is active
        if (!Boolean.TRUE.equals(requester.getEnabled())) {
            throw new ResourceNotFoundException("Purchase request not found.");
        }

        // 4. Only the owner can cancel
        if (!request.getRequester().getId().equals(requester.getId())) {
            throw new ResourceNotFoundException("Purchase request not found.");
        }

        // 5. Only DRAFT and SUBMITTED requests can be cancelled
        if (request.getStatus() != RequestStatus.DRAFT
                && request.getStatus() != RequestStatus.SUBMITTED) {
            throw new ConflictException(
                    "Only DRAFT or SUBMITTED requests can be cancelled."
            );
        }

        // 6. Remember the previous status
        RequestStatus previousStatus = request.getStatus();

        // 7. Change status
        request.setStatus(RequestStatus.CANCELLED);

        // 8. Record the cancellation
        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                request.getId(),
                AuditAction.CANCEL,
                previousStatus.name(),
                RequestStatus.CANCELLED.name(),
                requester,
                "Purchase request cancelled by its owner.",
                null
        );

        // 9. Save and return
        PurchaseRequest savedRequest = purchaseRequestRepository.saveAndFlush(request);
        return PurchaseRequestMapper.toResponse(savedRequest);
    }

}