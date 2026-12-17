
package com.procureflow.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateBudgetRequest(

        @NotNull
        Long departmentId,

        @NotNull
        @Min(2000)
        @Max(2100)
        Integer fiscalYear,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal allocatedAmount

) {}
