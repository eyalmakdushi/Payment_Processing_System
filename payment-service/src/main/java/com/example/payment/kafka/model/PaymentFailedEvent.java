package com.example.payment.kafka.model;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
public class PaymentFailedEvent extends PaymentEvent {
    private String failureReason;
    private String errorCode;
}