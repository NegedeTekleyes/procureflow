package com.procureflow.request.service;

import com.procureflow.audit.domain.AuditAction;
import com.procureflow.audit.domain.AuditEntityType;
import com.procureflow.common.exception.BusinessRuleException;
import com.procureflow.common.exception.ConflictException;
import com.procureflow.common.exception.ForbiddenException;
import com.procureflow.common.exception.ResourceNotFoundException;
import com.procureflow.org.domain.Role;
import com.procureflow.org.domain.User;
import com.procureflow.request.domain.LineItem;
import com.procureflow.request.domain.PurchaseRequest;
import com.procureflow.request.domain.RequestStatus;
import com.procureflow.request.repository.PurchaseRequestRepository;
import com.procureflow.org.service.UserService;
import com.procureflow.audit.service.AuditService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PurchaseRequestService {

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final UserService userService;
    private final AuditService auditService;
    private final RequestAccessPolicy requestAccessPolicy;
    public PurchaseRequestService(
            PurchaseRequestRepository purchaseRequestRepository,
            UserService userService,
            AuditService auditService,
            RequestAccessPolicy requestAccessPolicy
    ) {
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.userService = userService;
        this.auditService = auditService;
        this.requestAccessPolicy = requestAccessPolicy;
    }

    @Transactional
    public PurchaseRequest createDraft(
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

        return savedRequest;
    }

    @Transactional
    public PurchaseRequest addLineItem(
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

        return purchaseRequestRepository.save(request);
    }


    @Transactional
    public PurchaseRequest editDraft(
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

        return updatedRequest;
    }


    @Transactional(readOnly = true)
    public PurchaseRequest getById(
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

        return request;
    }


    @Transactional(readOnly = true)
    public Page<PurchaseRequest> getVisibleRequests(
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
        return purchaseRequestRepository.findVisibleRequests(
                requester.getId(),
                departmentId,
                canViewDepartmentRequests,
                canViewAllRequests,
                status,
                normalizedSearch,
                safePageable
        );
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
    public PurchaseRequest cancel(Long requestId, Long actorId) {

        PurchaseRequest request = purchaseRequestRepository.findById(requestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Purchase request not found."));

        User actor = userService.getById(actorId);

        // Only the request owner can cancel it.
        if (!request.getRequester().getId().equals(actor.getId())) {
            throw new ForbiddenException(
                    "You are not allowed to cancel this purchase request."
            );
        }

        // Only DRAFT and SUBMITTED requests can be cancelled.
        if (request.getStatus() != RequestStatus.DRAFT
                && request.getStatus() != RequestStatus.SUBMITTED) {
            throw new ConflictException(
                    "Only DRAFT or SUBMITTED requests can be cancelled."
            );
        }

        String previousStatus = request.getStatus().name();

        request.setStatus(RequestStatus.CANCELLED);

        PurchaseRequest savedRequest = purchaseRequestRepository.save(request);

        auditService.record(
                AuditEntityType.PURCHASE_REQUEST,
                savedRequest.getId(),
                AuditAction.CANCEL,
                previousStatus,
                RequestStatus.CANCELLED.name(),
                actor,
                null,
                null
        );

        return savedRequest;
    }


    @Transactional
    public PurchaseRequest cancelRequest(Long requestId, Long requesterId) {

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
        return purchaseRequestRepository.save(request);
    }

}