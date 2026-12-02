package com.ruzievaepifanova.glamourstay.exception;

// Наследование: своё исключение специализирует стандартный RuntimeException.
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
