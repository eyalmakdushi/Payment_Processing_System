package com.example.payment.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents a customer account in the payment processing system.
 * 
 * This entity stores all account-related information including account holder details,
 * balance information, transaction limits, and account status. Each account belongs to
 * a specific currency and has configurable daily limits for security and compliance.
 * 
 * Accounts can be in different states: ACTIVE (can perform transactions), INACTIVE 
 * (temporarily disabled), FROZEN (no transactions allowed), or CLOSED (permanently closed).
 * 
 * @author Payment Processing Team
 * @version 1.0.0
 * @since 1.0.0
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Document(collection = "accounts")
public class Account {
    @Id
    private String id;

    @Indexed(unique = true)
    private String accountNumber;

    private String accountHolderName;
    private String accountHolderEmail;
    private String accountHolderPhone;
    
    @Builder.Default
    private AccountType accountType = AccountType.CHECKING;

    @Indexed
    private String currency;

    @Builder.Default
    private BigDecimal balance = BigDecimal.ZERO;

    @Builder.Default
    private AccountStatus status = AccountStatus.ACTIVE;

    private BigDecimal dailyLimit;
    private Integer dailyTransactionLimit;

    @Builder.Default
    private Instant createdAt = Instant.now();

    /**
     * Enumeration of possible account statuses.
     * 
     * Account status determines transaction capabilities:
     * - ACTIVE: Can perform all transactions
     * - INACTIVE: Temporarily disabled, no transactions allowed
     * - FROZEN: Suspended due to security concerns, no transactions allowed
     * - CLOSED: Permanently closed, no transactions allowed
     */
    public enum AccountStatus { 
        /** Account is active and can perform transactions */
        ACTIVE, 
        
        /** Account is temporarily inactive, no transactions allowed */
        INACTIVE, 
        
        /** Account is frozen due to security concerns, no transactions allowed */
        FROZEN, 
        
        /** Account is permanently closed, no transactions allowed */
        CLOSED 
    }
    
    /**
     * Enumeration of account types.
     * 
     * Different account types may have different features, limits, and restrictions:
     * - CHECKING: Standard transactional account
     * - SAVINGS: Interest-bearing account with withdrawal restrictions
     * - BUSINESS: Commercial account with enhanced features
     */
    public enum AccountType { 
        /** Standard transactional account for everyday use */
        CHECKING, 
        
        /** Interest-bearing account with withdrawal restrictions */
        SAVINGS, 
        
        /** Commercial account with enhanced business features */
        BUSINESS 
    }
}
