package com.procureflow.web.dto;

public record PurchaseRequestSummary(
        Long totalRequests,
        Long pendingApproval,
        Long ordered,
        Long rejected
) {
}