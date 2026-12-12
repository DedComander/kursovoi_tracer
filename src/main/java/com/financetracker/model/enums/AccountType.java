package com.financetracker.model.enums;

public enum AccountType {
    CASH("Наличные"),
    CARD("Банковская карта"),
    E_WALLET("Электронный кошелёк"),
    SAVINGS("Накопительный");

    private final String label;

    AccountType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
