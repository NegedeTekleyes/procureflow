
package com.procureflow.web.dto;

import java.math.BigDecimal;

public record BudgetResponse(
        Long id,
        Long departmentId,
        String departmentName,
        Integer fiscalYear,
        BigDecimal allocatedAmount,
        BigDecimal spentAmount,
        BigDecimal remainingAmount
) {}
