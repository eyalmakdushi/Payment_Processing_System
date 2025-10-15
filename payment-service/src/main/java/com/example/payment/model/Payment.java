package com.example.payment.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents a payment transaction between two accounts in the payment processing system.
 * 
 * This entity stores all payment-related information including source and destination accounts,
 * transaction amounts, status tracking, and balance snapshots for audit purposes.
 * 
 * The payment goes through several states: PENDING → COMPLETED/FAILED → CANCELLED (optional)
 * 
 * @author Payment Processing Team
 * @version 1.0.0
 * @since 1.0.0
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Document(collection = "payments")
public class Payment {
    @Id
    private String id;

    @Indexed
    private String sourceAccountId;

    @Indexed
    private String destinationAccountId;

    private BigDecimal amount;
    private String currency; 
    private String description;

    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    @Indexed
    private String reference; 
    private String failureReason; 
    
    // Balance tracking for audit purposes
    private BigDecimal sourceBalanceBefore;
    private BigDecimal sourceBalanceAfter;
    private BigDecimal destinationBalanceBefore;
    private BigDecimal destinationBalanceAfter;

    @Builder.Default
    private Instant createdAt = Instant.now();
    private Instant updatedAt; 
    private Instant completedAt;

    /**
     * Enumeration of possible payment statuses.
     * 
     * The payment lifecycle follows this flow:
     * PENDING → COMPLETED (success) or FAILED (error) → CANCELLED (optional reversal)
     */
    public enum PaymentStatus { 
        /** Payment has been created but not yet processed */
        PENDING, 
        
        /** Payment has been successfully processed and completed */
        COMPLETED, 
        
        /** Payment processing failed due to validation or system errors */
        FAILED, 
        
        /** Payment was cancelled after completion (reversal transaction) */
        CANCELLED 
    }
}
