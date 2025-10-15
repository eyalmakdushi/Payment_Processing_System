package com.example.payment.service;

import com.example.payment.kafka.model.PaymentCompletedEvent;
import com.example.payment.kafka.publisher.PaymentEventPublisher;
import com.example.payment.model.Account;
import com.example.payment.model.Payment;
import com.example.payment.model.PaymentRequest;
import com.example.payment.model.PaymentResponse;
import com.example.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private AccountService accountService;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentEventPublisher eventPublisher;

    @Mock
    private org.springframework.data.mongodb.core.MongoTemplate mongoTemplate;

    @Mock
    private CacheService cacheService;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void createPayment_happyPath_persistsAndPublishesEvent() {
        // arrange
        Account src = Account.builder()
                .id("A1")
                .currency("USD")
                .balance(new BigDecimal("50.00"))
                .status(Account.AccountStatus.ACTIVE)
                .build();
        Account dst = Account.builder()
                .id("B2")
                .currency("USD")
                .balance(new BigDecimal("10.00"))
                .status(Account.AccountStatus.ACTIVE)
                .build();

        when(accountService.getAccount("A1")).thenReturn(src);
        when(accountService.getAccount("B2")).thenReturn(dst);

        Payment saved = Payment.builder()
                .id("p-123")
                .sourceAccountId("A1")
                .destinationAccountId("B2")
                .amount(new BigDecimal("10.00"))
                .currency("USD")
                .status(Payment.PaymentStatus.COMPLETED)
                .build();

        when(paymentRepository.save(any(Payment.class))).thenReturn(saved);

        PaymentRequest req = PaymentRequest.builder()
                .sourceAccountId("A1")
                .destinationAccountId("B2")
                .amount(new BigDecimal("10.00"))
                .currency("USD")
                .description("Test payment")
                .build();

        // daily limits stubs
        when(cacheService.getDailyTransactionCount("A1")).thenReturn(0L);
        when(cacheService.getDailyTransactionAmount("A1")).thenReturn(0L);
        when(cacheService.incrementDailyCounter(anyString(), anyString(), anyLong())).thenReturn(1L);

        // act
        PaymentResponse resp = paymentService.createPayment(req);

        // assert – נשמר תשלום והוחזר מזהה
        assertThat(resp.getPaymentId()).isEqualTo("p-123");
        assertThat(resp.getStatus()).isEqualTo("COMPLETED");

        // היתרות עודכנו ונשמרו דרך AccountService עם רענון קאש
        verify(accountService).saveAndRefreshCache(argThat(a ->
                a.getId().equals("A1") && a.getBalance().compareTo(new BigDecimal("40.00")) == 0));
        verify(accountService).saveAndRefreshCache(argThat(a ->
                a.getId().equals("B2") && a.getBalance().compareTo(new BigDecimal("20.00")) == 0));

        // פורסם אירוע Kafka
        ArgumentCaptor<PaymentCompletedEvent> eventCaptor = ArgumentCaptor.forClass(PaymentCompletedEvent.class);
        verify(eventPublisher, times(1)).publishPaymentCompleted(eventCaptor.capture());
        PaymentCompletedEvent evt = eventCaptor.getValue();
        assertThat(evt.getPaymentId()).isEqualTo("p-123");
        assertThat(evt.getSourceAccountId()).isEqualTo("A1");
        assertThat(evt.getDestinationAccountId()).isEqualTo("B2");
        assertThat(evt.getAmount()).isEqualTo(new BigDecimal("10.00"));
        assertThat(evt.getCurrency()).isEqualTo("USD");
        assertThat(evt.getStatus()).isEqualTo("COMPLETED");
    }
}
