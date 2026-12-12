package com.financetracker.dto;

import com.financetracker.model.Budget;

import java.math.BigDecimal;

/** Лимит вместе с суммой, израсходованной по категории за текущий месяц. */
public class BudgetView {

    private final Budget budget;
    private final BigDecimal spent;

    public BudgetView(Budget budget, BigDecimal spent) {
        this.budget = budget;
        this.spent = spent;
    }

    public Budget getBudget() {
        return budget;
    }

    public BigDecimal getSpent() {
        return spent;
    }

    /** true, если расходы за месяц превысили лимит. */
    public boolean isExceeded() {
        return spent.compareTo(budget.getLimitAmount()) > 0;
    }
}
