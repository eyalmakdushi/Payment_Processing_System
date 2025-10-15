package com.example.payment.model;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {
    private String paymentId;
    private String status;
    private String sourceAccountId;
    private String destinationAccountId;
    private BigDecimal amount;
    private String currency;
    private String description;
    private BigDecimal sourceBalanceAfter;
    private BigDecimal destinationBalanceAfter;
    private Instant createdAt;
    private Instant completedAt;
    private String reference;
}
