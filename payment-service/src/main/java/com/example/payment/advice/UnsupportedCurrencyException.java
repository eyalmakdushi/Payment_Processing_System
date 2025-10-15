package com.example.payment.advice;

public class UnsupportedCurrencyException extends BusinessException {
    public UnsupportedCurrencyException(String message) {
        super(message);
    }
}