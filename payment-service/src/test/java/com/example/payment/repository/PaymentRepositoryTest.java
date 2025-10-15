package com.example.payment.repository;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentRepositoryTest {

    @Test
    void verifyFindByAccountAndCreatedAtBetween_signature() {
        // Mock-based compile-time guard: ensure method is callable with expected args
        PaymentRepository repo = Mockito.mock(PaymentRepository.class);
        repo.findByAccountAndCreatedAtBetween("A1", Instant.now(), Instant.now());
        verify(repo, times(1)).findByAccountAndCreatedAtBetween(anyString(), any(Instant.class), any(Instant.class));
    }
}


