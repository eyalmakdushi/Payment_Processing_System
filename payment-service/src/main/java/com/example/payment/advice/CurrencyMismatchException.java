package com.example.payment.advice;

public class CurrencyMismatchException extends BusinessException {
    public CurrencyMismatchException(String message) {
        super(message);
    }
}