package com.procureflow.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PurchaseRequestResponse(
        Long id,
        String requestNumber,
        Long requesterId,
        String requesterName,
        Long departmentId,
        String departmentName,
        String title,
        String justification,
        String status,
        BigDecimal totalAmount,
        String rejectionReason,
        Instant submittedAt,
        Long version,
        List<LineItemResponse> items
) {
    public record LineItemResponse(
            Long id,
            String description,
            Integer quantity,
            BigDecimal unitCost,
            BigDecimal lineTotal
    ) {}
}