package com.procureflow.controller;

import com.procureflow.service.DashboardAnalyticsService;
import com.procureflow.web.dto.PurchaseRequestSummary;
import com.procureflow.web.dto.PurchaseRequestTrendPoint;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/dashboard/analytics")
public class DashboardAnalyticsController {

    private final DashboardAnalyticsService dashboardAnalyticsService;

    public DashboardAnalyticsController(
            DashboardAnalyticsService dashboardAnalyticsService
    ) {
        this.dashboardAnalyticsService = dashboardAnalyticsService;
    }

    @GetMapping("/purchase-request-trend")
    public ResponseEntity<List<PurchaseRequestTrendPoint>> getPurchaseRequestTrend(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate from,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate to,

            @AuthenticationPrincipal Jwt jwt
    ) {

        Long userId = Long.valueOf(jwt.getSubject());

        List<PurchaseRequestTrendPoint> trend =
                dashboardAnalyticsService.getPurchaseRequestTrend(
                        userId,
                        from,
                        to
                );

        return ResponseEntity.ok(trend);
    }

    @GetMapping("/purchase-request-summary")
public ResponseEntity<PurchaseRequestSummary> getPurchaseRequestSummary(
        @AuthenticationPrincipal Jwt jwt
) {
    Long userId = Long.valueOf(jwt.getSubject());

    return ResponseEntity.ok(
            dashboardAnalyticsService.getPurchaseRequestSummary(userId)
    );
}
}