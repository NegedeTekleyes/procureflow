package com.procureflow.dtos;

import java.math.BigDecimal;

public record LineItemInput(
        String description,
        Integer quantity,
        BigDecimal unitCost
) {
}
