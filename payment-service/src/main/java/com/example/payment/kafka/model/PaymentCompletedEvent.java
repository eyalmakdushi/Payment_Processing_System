package com.example.payment.kafka.model;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
public class PaymentCompletedEvent extends PaymentEvent {
    private BigDecimal sourceBalanceAfter;
    private BigDecimal destinationBalanceAfter;
}
