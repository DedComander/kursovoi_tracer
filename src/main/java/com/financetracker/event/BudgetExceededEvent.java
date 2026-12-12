package com.financetracker.event;

import com.financetracker.model.enums.Currency;

import java.math.BigDecimal;

/**
 * Событие «расход превысил месячный лимит».
 * Публикуется внутри транзакции и обрабатывается после её успешного коммита:
 * если сохранение уведомления откатится, письмо не уйдёт.
 */
public record BudgetExceededEvent(
        String email,
        String userName,
        String categoryName,
        BigDecimal spent,
        BigDecimal limit,
        BigDecimal overrun,
        Currency currency,
        String periodLabel
) {
}