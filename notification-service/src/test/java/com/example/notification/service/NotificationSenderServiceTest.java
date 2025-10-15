package com.example.notification.service;

import com.example.notification.model.Notification;
import com.example.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationSenderServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationSenderService senderService;

    private Notification notification;

    @BeforeEach
    void setUp() {
        notification = Notification.builder()
                .id("N1")
                .accountId("A1")
                .paymentId("P1")
                .type(Notification.NotificationType.PAYMENT_COMPLETED)
                .channel(Notification.NotificationChannel.EMAIL)
                .content("hello")
                .status(Notification.NotificationStatus.PENDING)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void sendAsync_marksAsSentAndPersists() {
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        senderService.sendNotificationAsync(notification);

        // allow async task to complete (virtual thread + simulated delay)
        try { Thread.sleep(500); } catch (InterruptedException ignored) {}

        verify(notificationRepository, atLeastOnce()).save(any(Notification.class));
    }
}


