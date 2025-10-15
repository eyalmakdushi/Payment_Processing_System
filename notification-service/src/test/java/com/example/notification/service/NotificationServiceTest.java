package com.example.notification.service;

import com.example.notification.model.Notification;
import com.example.notification.model.NotificationResponse;
import com.example.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private NotificationTemplateService templateService;
    @Mock
    private NotificationSenderService senderService;

    @InjectMocks
    private NotificationService notificationService;

    private Notification notif;

    @BeforeEach
    void setUp() {
        notif = Notification.builder()
                .id("N1")
                .paymentId("P1")
                .accountId("A1")
                .type(Notification.NotificationType.PAYMENT_COMPLETED)
                .channel(Notification.NotificationChannel.EMAIL)
                .status(Notification.NotificationStatus.PENDING)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void getNotificationsByPaymentId_mapsResponses() {
        when(notificationRepository.findByPaymentId("P1")).thenReturn(List.of(notif));

        List<NotificationResponse> result = notificationService.getNotificationsByPaymentId("P1");

        assertEquals(1, result.size());
        assertEquals("P1", result.get(0).getPaymentId());
    }

    @Test
    void getNotificationsByAccountId_returnsPage() {
        when(notificationRepository.findByAccountId(eq("A1"), any())).thenReturn(new PageImpl<>(List.of(notif)));
        Page<NotificationResponse> page = notificationService.getNotificationsByAccountId("A1", 0, 10, null, null, null, null);
        assertEquals(1, page.getTotalElements());
    }
}


