package com.procureflow.service;

import com.procureflow.common.exception.BusinessRuleException;
import com.procureflow.entites.User;
import com.procureflow.enums.Role;
import com.procureflow.repository.PurchaseRequestRepository;
import com.procureflow.repository.PurchaseRequestTrendProjection;
import com.procureflow.web.dto.PurchaseRequestTrendPoint;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.procureflow.repository.PurchaseRequestSummaryProjection;
import com.procureflow.web.dto.PurchaseRequestSummary;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class DashboardAnalyticsService {

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final UserService userService;

    public DashboardAnalyticsService(
            PurchaseRequestRepository purchaseRequestRepository,
            UserService userService
    ) {
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<PurchaseRequestTrendPoint> getPurchaseRequestTrend(
            Long requesterId,
            LocalDate from,
            LocalDate to
    ) {

        // 1. Validate the requested date range.
        if (from == null || to == null || from.isAfter(to)) {
            throw new BusinessRuleException(
                    "The start date must be before or equal to the end date."
            );
        }

        if (ChronoUnit.DAYS.between(from, to) > 366) {
            throw new BusinessRuleException(
                    "The requested date range cannot exceed 366 days."
            );
        }

        // 2. Retrieve the authenticated user.
        User requester = userService.getById(requesterId);

        // 3. Verify that the user is active and has a valid role.
        if (!Boolean.TRUE.equals(requester.getEnabled())
                || requester.getRole() == null) {
            throw new BusinessRuleException(
                    "You are not authorized to access dashboard analytics."
            );
        }

        // 4. Determine which requests the user can see.
        Role role = requester.getRole();

        boolean canViewDepartmentRequests =
                role == Role.MANAGER;

        boolean canViewAllRequests =
                role == Role.FINANCE || role == Role.ADMIN;

        Long departmentId = requester.getDepartment() != null
                ? requester.getDepartment().getId()
                : null;

        // 5. Convert the date range into UTC timestamp boundaries.
        Instant fromInclusive = from
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Instant toExclusive = to
                .plusDays(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        // 6. Retrieve grouped counts from PostgreSQL.
        List<PurchaseRequestTrendProjection> results =
                purchaseRequestRepository.findSubmissionTrend(
                        requester.getId(),
                        departmentId,
                        canViewDepartmentRequests,
                        canViewAllRequests,
                        fromInclusive,
                        toExclusive
                );

        // 7. Convert repository projections into response DTOs.
        return results.stream()
                .map(result -> new PurchaseRequestTrendPoint(
                        result.getRequestDate(),
                        result.getRequestCount()
                ))
                .toList();
    }

    public PurchaseRequestSummary getPurchaseRequestSummary(Long requesterId) {

    User requester = userService.getById(requesterId);

    Role role = requester.getRole();

    boolean canViewDepartmentRequests = role == Role.MANAGER;

    boolean canViewAllRequests =
            role == Role.FINANCE || role == Role.ADMIN;

    Long departmentId = requester.getDepartment() != null
            ? requester.getDepartment().getId()
            : null;

    PurchaseRequestSummaryProjection summary =
            purchaseRequestRepository.getPurchaseRequestSummary(
                    requesterId,
                    departmentId,
                    canViewDepartmentRequests,
                    canViewAllRequests
            );

    return new PurchaseRequestSummary(
            summary.getTotalRequests(),
            summary.getPendingApproval(),
            summary.getOrdered(),
            summary.getRejected()
    );
}
}