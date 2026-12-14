package com.financetracker.dto.api;

import java.math.BigDecimal;

public record AccountResponse(
        Integer id,
        String name,
        String type,
        String currency,
        BigDecimal balance,
        BigDecimal balanceInBase) {
}