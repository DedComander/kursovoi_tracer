package com.financetracker.dto;

import com.financetracker.model.enums.AccountType;
import com.financetracker.model.enums.Currency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class AccountForm {

    @NotBlank(message = "Введите название счёта")
    @Size(max = 100, message = "Не более 100 символов")
    private String name;

    @NotNull(message = "Выберите тип счёта")
    private AccountType type = AccountType.CARD;

    @NotNull(message = "Выберите валюту")
    private Currency currency = Currency.RUB;

    @NotNull(message = "Укажите начальный баланс")
    @DecimalMin(value = "0.00", message = "Баланс не может быть отрицательным")
    @Digits(integer = 13, fraction = 2, message = "Не более 13 цифр до запятой и 2 после")
    private BigDecimal balance = BigDecimal.ZERO;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public AccountType getType() { return type; }
    public void setType(AccountType type) { this.type = type; }
    public Currency getCurrency() { return currency; }
    public void setCurrency(Currency currency) { this.currency = currency; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}
