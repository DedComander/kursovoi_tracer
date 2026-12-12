package com.financetracker.dto;

import com.financetracker.model.enums.Currency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class BudgetForm {

    @NotNull(message = "Выберите категорию расходов")
    private Integer categoryId;

    @NotNull(message = "Укажите сумму лимита")
    @DecimalMin(value = "0.01", message = "Лимит должен быть больше нуля")
    @Digits(integer = 13, fraction = 2, message = "Не более 13 цифр до запятой и 2 после")
    private BigDecimal limitAmount;

    @NotNull(message = "Выберите валюту")
    private Currency currency = Currency.RUB;

    public Integer getCategoryId() { return categoryId; }
    public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
    public BigDecimal getLimitAmount() { return limitAmount; }
    public void setLimitAmount(BigDecimal limitAmount) { this.limitAmount = limitAmount; }
    public Currency getCurrency() { return currency; }
    public void setCurrency(Currency currency) { this.currency = currency; }
}
