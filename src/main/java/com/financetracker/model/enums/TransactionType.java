package com.financetracker.model.enums;

public enum TransactionType {
    INCOME("Доход"),
    EXPENSE("Расход"),
    TRANSFER("Перевод");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
