package com.example.payment.controller;

import com.example.payment.model.PaymentRequest;
import com.example.payment.model.PaymentResponse;
import com.example.payment.service.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.annotation.Resource;
import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Resource
    private MockMvc mvc;

    @MockBean
    private PaymentService paymentService;

    private final ObjectMapper om = new ObjectMapper();

    @Test
    void create_returnsOk() throws Exception {
        when(paymentService.createPayment(any(PaymentRequest.class)))
                .thenReturn(PaymentResponse.builder().paymentId("p-123").status("COMPLETED").build());

        var body = PaymentRequest.builder()
                .sourceAccountId("A1")
                .destinationAccountId("B2")
                .amount(new BigDecimal("10.00"))
                .currency("USD")
                .description("Test payment")
                .build();
        mvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentId").value("p-123"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}
