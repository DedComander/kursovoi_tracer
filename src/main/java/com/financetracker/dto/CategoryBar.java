package com.financetracker.dto;

import java.math.BigDecimal;

/** Доля категории в расходах за месяц — для полосок на дашборде. */
public record CategoryBar(String category, BigDecimal amount, int percent) {
}
