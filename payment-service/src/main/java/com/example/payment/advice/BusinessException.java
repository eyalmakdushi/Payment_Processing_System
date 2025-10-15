package com.example.payment.advice;

/**
 * Base exception class for all business logic violations in the payment system.
 * 
 * This exception is thrown when business rules are violated or when operations
 * cannot be completed due to business constraints (e.g., insufficient balance,
 * account not found, invalid currency, etc.).
 * 
 * All business exceptions are handled by the GlobalExceptionHandler and converted
 * to appropriate HTTP error responses with proper error codes and messages.
 * 
 * @author Payment Processing Team
 * @version 1.0.0
 * @since 1.0.0
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) { 
        super(message); 
    }
}
