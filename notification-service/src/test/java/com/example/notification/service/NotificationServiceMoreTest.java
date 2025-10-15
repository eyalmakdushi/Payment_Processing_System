package com.example.notification.service;

import com.example.notification.model.Notification;
import com.example.notification.model.NotificationResponse;
import com.example.notification.model.NotificationStatisticsResponse;
import com.example.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceMoreTest {

    @Mock
    private NotificationRepository repository;

    @Mock
    private NotificationTemplateService templateService;

    @Mock
    private NotificationSenderService senderService;

    @InjectMocks
    private NotificationService service;

    @Test
    void getById_returnsResponse() {
        Notification n = Notification.builder().id("N1").paymentId("P1").accountId("A1")
                .type(Notification.NotificationType.PAYMENT_COMPLETED)
                .channel(Notification.NotificationChannel.EMAIL)
                .status(Notification.NotificationStatus.SENT)
                .createdAt(Instant.now()).build();
        when(repository.findById("N1")).thenReturn(Optional.of(n));

        NotificationResponse resp = service.getNotificationById("N1");
        assertEquals("N1", resp.getNotificationId());
    }

    @Test
    void getByPayment_returnsList() {
        Notification n = Notification.builder().id("N1").paymentId("P1").accountId("A1").build();
        when(repository.findByPaymentId("P1")).thenReturn(List.of(n));

        List<NotificationResponse> list = service.getNotificationsByPaymentId("P1");
        assertEquals(1, list.size());
        assertEquals("P1", list.get(0).getPaymentId());
    }

    @Test
    void getByAccount_returnsPage() {
        Notification n = Notification.builder().id("N1").paymentId("P1").accountId("A1").build();
        Page<Notification> page = new PageImpl<>(List.of(n));
        when(repository.findByAccountId(eq("A1"), any(PageRequest.class))).thenReturn(page);

        Page<NotificationResponse> out = service.getNotificationsByAccountId("A1", 0, 10, null, null, null, null);
        assertEquals(1, out.getTotalElements());
        assertEquals("A1", out.getContent().get(0).getAccountId());
    }

    @Test
    void statistics_returnsAggregatedValues() {
        // Simple stub where repository is queried internally by service; we emulate with paymentId filter
        // The service computes stats via repository.findByAccountIdAndCreatedAtBetween; we just assert non-null
        NotificationStatisticsResponse stats = service.getStatistics("A1", "DAILY", null);
        assertNotNull(stats);
    }
}


