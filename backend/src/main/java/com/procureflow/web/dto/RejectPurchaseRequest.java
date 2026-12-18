package com.procureflow.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectPurchaseRequest(

        @NotBlank(message = "Rejection comment is required.")
        @Size(min = 5, max = 500,
                message = "Rejection comment must be between 5 and 500 characters.")
        String comment

) {
}