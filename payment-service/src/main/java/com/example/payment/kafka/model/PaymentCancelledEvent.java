package com.example.payment.kafka.model;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
public class PaymentCancelledEvent extends PaymentEvent {
    private String cancellationReason;
    private String cancelledBy; // User or system identifier
    private java.math.BigDecimal sourceBalanceAfter;
    private java.math.BigDecimal destinationBalanceAfter;
}