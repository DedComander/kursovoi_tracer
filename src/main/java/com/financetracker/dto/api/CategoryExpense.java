package com.financetracker.dto.api;

import java.math.BigDecimal;

public record CategoryExpense(String category, BigDecimal amount) {
}