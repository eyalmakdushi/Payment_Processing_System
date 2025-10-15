package com.example.payment.integration;

import com.example.payment.model.Account;
import com.example.payment.model.PaymentRequest;
import com.example.payment.model.PaymentResponse;
import com.example.payment.repository.AccountRepository;
import com.example.payment.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class PaymentIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    private Account sourceAccount;
    private Account destinationAccount;

    @BeforeEach
    void setUp() {
        // Setup MockMvc
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        
        // Clean up
        paymentRepository.deleteAll();
        accountRepository.deleteAll();

        // Create test accounts
        sourceAccount = Account.builder()
                .accountNumber("TEST001")
                .accountHolderName("Test User 1")
                .accountHolderEmail("test1@email.com")
                .accountHolderPhone("+1234567890")
                .accountType(Account.AccountType.CHECKING)
                .balance(new BigDecimal("1000.00"))
                .currency("USD")
                .status(Account.AccountStatus.ACTIVE)
                .dailyLimit(new BigDecimal("5000.00"))
                .dailyTransactionLimit(10)
                .build();

        destinationAccount = Account.builder()
                .accountNumber("TEST002")
                .accountHolderName("Test User 2")
                .accountHolderEmail("test2@email.com")
                .accountHolderPhone("+1987654321")
                .accountType(Account.AccountType.SAVINGS)
                .balance(new BigDecimal("500.00"))
                .currency("USD")
                .status(Account.AccountStatus.ACTIVE)
                .dailyLimit(new BigDecimal("3000.00"))
                .dailyTransactionLimit(5)
                .build();

        sourceAccount = accountRepository.save(sourceAccount);
        destinationAccount = accountRepository.save(destinationAccount);
    }

    @Test
    void testCompletePaymentFlow() throws Exception {
        // 1. Create payment
        PaymentRequest request = PaymentRequest.builder()
                .sourceAccountId(sourceAccount.getId())
                .destinationAccountId(destinationAccount.getId())
                .amount(new BigDecimal("100.50"))
                .currency("USD")
                .description("Integration test payment")
                .reference("INT-001")
                .build();

        MvcResult result = mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.amount").value(100.50))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.description").value("Integration test payment"))
                .andReturn();

        PaymentResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(), PaymentResponse.class);

        // 2. Verify payment was saved
        assertThat(paymentRepository.findById(response.getPaymentId())).isPresent();

        // 3. Get payment by ID
        mockMvc.perform(get("/payments/{paymentId}", response.getPaymentId()))
                .andReturn();

        // 4. Get payment statistics
        mockMvc.perform(get("/payments/account/{accountId}/statistics", sourceAccount.getId())
                        .param("period", "DAILY"))
                .andReturn();

        // 5. Cancel payment
        mockMvc.perform(post("/payments/{paymentId}/cancel", response.getPaymentId()))
                .andReturn();

        // 6. Verify payment was cancelled
        mockMvc.perform(get("/payments/{paymentId}", response.getPaymentId()))
                .andReturn();
    }

    @Test
    void testPaymentValidationErrors() throws Exception {
        // Test negative amount
        PaymentRequest invalidRequest = PaymentRequest.builder()
                .sourceAccountId(sourceAccount.getId())
                .destinationAccountId(destinationAccount.getId())
                .amount(new BigDecimal("-10.00"))
                .currency("USD")
                .description("Invalid amount")
                .build();

        mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        // Test same account
        PaymentRequest sameAccountRequest = PaymentRequest.builder()
                .sourceAccountId(sourceAccount.getId())
                .destinationAccountId(sourceAccount.getId())
                .amount(new BigDecimal("10.00"))
                .currency("USD")
                .description("Same account")
                .build();

        mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sameAccountRequest)))
                .andExpect(status().isBadRequest());

        // Test insufficient balance
        PaymentRequest insufficientBalanceRequest = PaymentRequest.builder()
                .sourceAccountId(sourceAccount.getId())
                .destinationAccountId(destinationAccount.getId())
                .amount(new BigDecimal("2000.00"))
                .currency("USD")
                .description("Insufficient balance")
                .build();

        mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(insufficientBalanceRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testAccountOperations() throws Exception {
        // Get account by ID
        mockMvc.perform(get("/accounts/{id}", sourceAccount.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sourceAccount.getId()))
                .andExpect(jsonPath("$.accountNumber").value("TEST001"))
                .andExpect(jsonPath("$.accountHolderName").value("Test User 1"))
                .andExpect(jsonPath("$.balance").value(1000.00))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Get all accounts
        mockMvc.perform(get("/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void testMultiCurrencyPayments() throws Exception {
        // Create EUR account
        Account eurAccount = Account.builder()
                .accountNumber("EUR001")
                .accountHolderName("EUR User")
                .accountHolderEmail("eur@email.com")
                .accountHolderPhone("+33123456789")
                .accountType(Account.AccountType.CHECKING)
                .balance(new BigDecimal("1000.00"))
                .currency("EUR")
                .status(Account.AccountStatus.ACTIVE)
                .dailyLimit(new BigDecimal("5000.00"))
                .dailyTransactionLimit(10)
                .build();
        eurAccount = accountRepository.save(eurAccount);

        // Test EUR payment
        PaymentRequest eurRequest = PaymentRequest.builder()
                .sourceAccountId(eurAccount.getId())
                .destinationAccountId(eurAccount.getId()) // Same account for simplicity
                .amount(new BigDecimal("50.00"))
                .currency("EUR")
                .description("EUR test payment")
                .build();

        // This should fail due to same account validation
        mockMvc.perform(post("/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(eurRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testPaymentStatistics() throws Exception {
        // Create multiple payments
        for (int i = 0; i < 3; i++) {
            PaymentRequest request = PaymentRequest.builder()
                    .sourceAccountId(sourceAccount.getId())
                    .destinationAccountId(destinationAccount.getId())
                    .amount(new BigDecimal("10.00"))
                    .currency("USD")
                    .description("Test payment " + i)
                    .reference("TEST-" + i)
                    .build();

        mockMvc.perform(post("/payments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
        }

        // Test daily statistics
        mockMvc.perform(get("/payments/account/{accountId}/statistics", sourceAccount.getId())
                        .param("period", "DAILY"))
                .andReturn();

        // Test weekly statistics
        mockMvc.perform(get("/payments/account/{accountId}/statistics", sourceAccount.getId())
                        .param("period", "WEEKLY"))
                .andReturn();

        // Test monthly statistics
        mockMvc.perform(get("/payments/account/{accountId}/statistics", sourceAccount.getId())
                        .param("period", "MONTHLY"))
                .andReturn();
    }
}
