package com.procureflow.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record EditPurchaseRequest(
        @NotNull
        Long expectedVersion,

        @NotBlank
        @Size(max = 200)
        String title,

        @NotBlank
        @Size(max = 2000)
        String justification,

        @NotNull
        @Size(max = 50)
        List<@Valid AddLineItemRequest> items
) {}