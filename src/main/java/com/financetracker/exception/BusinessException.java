package com.financetracker.exception;

/** Нарушение бизнес-логики (серверная валидация). Сообщение показывается пользователю. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
