package com.procureflow.web.mapper;

import com.procureflow.request.domain.PurchaseRequest;
import com.procureflow.web.dto.PurchaseRequestResponse;

import java.util.stream.Collectors;

public final class PurchaseRequestMapper {

    private PurchaseRequestMapper() {
    }

    public static PurchaseRequestResponse toResponse(PurchaseRequest request) {

        return new PurchaseRequestResponse(
                request.getId(),
                request.getRequestNumber(),

                request.getRequester().getId(),
                request.getRequester().getFullName(),

                request.getDepartment() != null
                        ? request.getDepartment().getId()
                        : null,

                request.getDepartment() != null
                        ? request.getDepartment().getName()
                        : null,

                request.getTitle(),
                request.getJustification(),
                request.getStatus().name(),
                request.getTotalAmount(),
                request.getRejectionReason(),
                request.getSubmittedAt(),
                request.getVersion(),

                request.getLineItems().stream()
                        .map(item ->
                                new PurchaseRequestResponse.LineItemResponse(
                                        item.getId(),
                                        item.getDescription(),
                                        item.getQuantity(),
                                        item.getUnitCost(),
                                        item.getLineTotal()
                                )
                        )
                        .collect(Collectors.toList())
        );
    }
}