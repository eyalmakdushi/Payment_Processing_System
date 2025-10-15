package com.example.payment.model;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class PaymentStatisticsResponse {
    private String accountId;
    private String period;         // DAILY / WEEKLY / MONTHLY
    private Instant periodStart;
    private Instant periodEnd;
    private long totalTransactions;
    private BigDecimal totalAmount;
    private BigDecimal averageAmount;
}
