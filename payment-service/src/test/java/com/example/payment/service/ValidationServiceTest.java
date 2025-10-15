package com.example.payment.service;

import com.example.payment.advice.BusinessException;
import com.example.payment.model.Account;
import com.example.payment.model.PaymentRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ValidationServiceTest {

    private ValidationService validationService;
    private Account source;
    private Account dest;
    private PaymentRequest req;

    @BeforeEach
    void setUp() {
        validationService = new ValidationService();
        source = Account.builder().id("S1").currency("USD").status(Account.AccountStatus.ACTIVE).balance(new BigDecimal("100.00")).build();
        dest = Account.builder().id("D1").currency("USD").status(Account.AccountStatus.ACTIVE).balance(new BigDecimal("0.00")).build();
        req = PaymentRequest.builder()
                .sourceAccountId("S1")
                .destinationAccountId("D1")
                .amount(new BigDecimal("50.00"))
                .currency("USD")
                .build();
    }

    @Test
    void validatePaymentRequest_happyPath() {
        assertDoesNotThrow(() -> validationService.validatePaymentRequest(req, source, dest));
    }

    @Test
    void validatePaymentRequest_negativeAmount_throws() {
        req.setAmount(new BigDecimal("-1"));
        assertThrows(BusinessException.class, () -> validationService.validatePaymentRequest(req, source, dest));
    }

    @Test
    void validatePaymentRequest_sameAccount_throws() {
        req.setDestinationAccountId("S1");
        assertThrows(RuntimeException.class, () -> validationService.validatePaymentRequest(req, source, dest));
    }

    @Test
    void validatePaymentRequest_currencyMismatch_throws() {
        dest.setCurrency("EUR");
        assertThrows(RuntimeException.class, () -> validationService.validatePaymentRequest(req, source, dest));
    }

    @Test
    void validatePaymentRequest_insufficientBalance_throws() {
        req.setAmount(new BigDecimal("500.00"));
        assertThrows(RuntimeException.class, () -> validationService.validatePaymentRequest(req, source, dest));
    }
}


