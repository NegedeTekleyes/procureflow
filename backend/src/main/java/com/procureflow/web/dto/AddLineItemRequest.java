package com.procureflow.web.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record AddLineItemRequest(
        @NotBlank
        @Size(max = 300)
        String description,

        @NotNull
        @Min(1)
        @Max(100000)
        Integer quantity,

        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 7, fraction = 2)
        BigDecimal unitCost
) {}