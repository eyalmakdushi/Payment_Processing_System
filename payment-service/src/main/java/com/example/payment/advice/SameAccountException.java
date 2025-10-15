package com.example.payment.advice;

public class SameAccountException extends BusinessException {
    public SameAccountException(String message) {
        super(message);
    }
}