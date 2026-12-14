package com.financetracker.dto.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReportSummary(
        LocalDate from,
        LocalDate to,
        String currency,
        BigDecimal income,
        BigDecimal expense,
        BigDecimal balance,
        int transactionCount,
        List<CategoryExpense> expensesByCategory) {
}