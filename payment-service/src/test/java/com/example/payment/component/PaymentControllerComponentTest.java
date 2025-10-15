package com.example.payment.component;

import com.example.payment.model.PaymentRequest;
import com.example.payment.model.PaymentResponse;
import com.example.payment.model.PaymentStatisticsResponse;
import com.example.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = com.example.payment.controller.PaymentController.class)
@AutoConfigureMockMvc
class PaymentControllerComponentTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private com.example.payment.service.PaymentService paymentService;

    @Test
    void create_returns201AndBody() throws Exception {
        PaymentResponse resp = PaymentResponse.builder()
                .paymentId("P1")
                .status("COMPLETED")
                .sourceAccountId("A1")
                .destinationAccountId("A2")
                .amount(new BigDecimal("100.50"))
                .currency("USD")
                .createdAt(Instant.now())
                .build();
        when(paymentService.createPayment(any(PaymentRequest.class))).thenReturn(resp);

        String body = "{" +
                "\"sourceAccountId\":\"A1\"," +
                "\"destinationAccountId\":\"A2\"," +
                "\"amount\":100.5," +
                "\"currency\":\"USD\"}";

        mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentId", is("P1")))
                .andExpect(jsonPath("$.status", is("COMPLETED")));
    }

    @Test
    void getStatistics_returns200() throws Exception {
        PaymentStatisticsResponse stats = PaymentStatisticsResponse.builder()
                .accountId("A1")
                .period("DAILY")
                .periodStart(Instant.now())
                .periodEnd(Instant.now())
                .totalTransactions(3)
                .totalAmount(new BigDecimal("301.00"))
                .averageAmount(new BigDecimal("100.33"))
                .build();
        when(paymentService.getStatistics(eq("A1"), eq("DAILY"), any())).thenReturn(stats);

        mockMvc.perform(get("/payments/account/{accountId}/statistics", "A1")
                        .param("period", "DAILY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId", is("A1")))
                .andExpect(jsonPath("$.totalTransactions", is(3)));
    }
}


