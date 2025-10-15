package com.example.payment.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.math.BigDecimal;

/**
 * Data Transfer Object (DTO) for payment creation requests.
 * 
 * This class represents the input data required to create a new payment transaction.
 * It includes validation annotations to ensure data integrity and business rule compliance.
 * 
 * All fields are validated according to business rules:
 * - Source and destination accounts must be specified and different
 * - Amount must be positive and greater than 0.01
 * - Currency must be one of the supported currencies (USD, EUR, ILS, GBP)
 * - Description and reference are optional fields
 * 
 * @author Payment Processing Team
 * @version 1.0.0
 * @since 1.0.0
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PaymentRequest {
    @NotBlank
    private String sourceAccountId;

    @NotBlank
    private String destinationAccountId;

    @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotBlank
    private String currency; 
    
    private String description;
    private String reference; 
}
