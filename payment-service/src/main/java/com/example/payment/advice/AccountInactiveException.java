package com.example.payment.advice;

public class AccountInactiveException extends BusinessException {
    public AccountInactiveException(String message) {
        super(message);
    }
}