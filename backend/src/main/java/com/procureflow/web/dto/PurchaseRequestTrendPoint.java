package com.procureflow.web.dto;

import java.time.LocalDate;

public record PurchaseRequestTrendPoint(
        LocalDate date,
        Long count
) {
}