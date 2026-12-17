
package com.procureflow.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateBudgetRequest(

        @NotNull
        @DecimalMin("0.01")
        BigDecimal allocatedAmount

) {}
