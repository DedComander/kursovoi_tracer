package com.financetracker.dto;

import com.financetracker.exception.BusinessException;

import java.time.LocalDate;


public record ReportPeriod(LocalDate from, LocalDate to) {

    public static ReportPeriod resolve(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.withDayOfMonth(1);
        if (start.isAfter(end)) {
            throw new BusinessException("Дата начала не может быть позже даты окончания");
        }
        return new ReportPeriod(start, end);
    }
}