package com.financetracker.dto.api;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionResponse(
        Integer id,
        LocalDate date,
        String type,
        String category,
        String account,
        BigDecimal amount,
        String currency,
        BigDecimal amountBase,
        String description) {
}