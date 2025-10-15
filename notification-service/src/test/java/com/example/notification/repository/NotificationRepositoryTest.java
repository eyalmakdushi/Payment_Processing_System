package com.example.notification.repository;

import com.example.notification.model.Notification;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;

class NotificationRepositoryTest {
    @Test
    void verifyRepositoryMethods_callable() {
        NotificationRepository repo = Mockito.mock(NotificationRepository.class);
        repo.findByPaymentId("P1");
        repo.findByAccountId("A1", PageRequest.of(0, 10));
        repo.findByAccountIdAndCreatedAtBetween("A1", Instant.now(), Instant.now());
        repo.findByStatusAndRetryCountLessThan(Notification.NotificationStatus.FAILED, 3);

        verify(repo).findByPaymentId(anyString());
        verify(repo).findByAccountId(anyString(), any());
        verify(repo).findByAccountIdAndCreatedAtBetween(anyString(), any(Instant.class), any(Instant.class));
        verify(repo).findByStatusAndRetryCountLessThan(any(), anyInt());
    }
}


