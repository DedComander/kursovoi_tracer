package com.financetracker.dto.api;

import java.math.BigDecimal;

public record BudgetResponse(
        Integer id,
        String category,
        BigDecimal limitAmount,
        BigDecimal spent,
        String currency,
        boolean exceeded) {
}