package com.example.payment.kafka.model;

import lombok.Data;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Abstract base class for all payment-related Kafka events.
 * 
 * This class defines the common structure for payment events that are published
 * to Kafka for downstream processing by other services (e.g., Notification Service).
 * 
 * All payment events contain core payment information including account details,
 * transaction amounts, and metadata for event processing and tracing.
 * 
 * @author Payment Processing Team
 * @version 1.0.0
 * @since 1.0.0
 */
@Data
@SuperBuilder
public abstract class PaymentEvent {
    private String eventId;
    private String eventType;
    private String paymentId;
    private String sourceAccountId;
    private String sourceAccountHolderName;
    private String sourceAccountHolderEmail;
    private String sourceAccountHolderPhone;
    private String destinationAccountId;
    private String destinationAccountHolderName;
    private String destinationAccountHolderEmail;
    private BigDecimal amount;
    private String currency;
    private String description;
    private String status;
    private Instant timestamp;
    private String reference;
    private String traceId; // For distributed tracing
}