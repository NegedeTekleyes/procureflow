package com.procureflow.request.service;

import java.math.BigDecimal;

public record LineItemInput(
        String description,
        Integer quantity,
        BigDecimal unitCost
) {
}
