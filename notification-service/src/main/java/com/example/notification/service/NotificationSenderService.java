package com.example.notification.service;

import com.example.notification.model.Notification;
import com.example.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Simulated notification delivery service using virtual threads.
 *
 * Sends EMAIL/SMS by logging and updating status to SENT asynchronously.
 * In production, this would integrate with external providers.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationSenderService {

    private final NotificationRepository notificationRepository;

    public void sendNotificationAsync(Notification notification) {
        // Use Virtual Threads for async processing
        Thread.startVirtualThread(() -> {
            sendNotification(notification);
        });
    }

    public void sendNotification(Notification notification) {
        try {
            log.info("Sending {} notification to {} via {}", 
                    notification.getType(), 
                    notification.getRecipientEmail() != null ? notification.getRecipientEmail() : notification.getRecipientPhone(),
                    notification.getChannel());

            // Simulate sending notification (in real implementation, integrate with email/SMS providers)
            boolean success = simulateNotificationSending(notification);

            if (success) {
                notification.setStatus(Notification.NotificationStatus.SENT);
                notification.setSentAt(Instant.now());
                log.info("Successfully sent notification: {}", notification.getId());
            } else {
                notification.setStatus(Notification.NotificationStatus.FAILED);
                notification.setFailureReason("Simulated failure");
                log.warn("Failed to send notification: {}", notification.getId());
            }

            notification.setUpdatedAt(Instant.now());
            notificationRepository.save(notification);

        } catch (Exception e) {
            log.error("Error sending notification: {}", notification.getId(), e);
            notification.setStatus(Notification.NotificationStatus.FAILED);
            notification.setFailureReason("Exception: " + e.getMessage());
            notification.setUpdatedAt(Instant.now());
            notificationRepository.save(notification);
        }
    }

    private boolean simulateNotificationSending(Notification notification) {
        // Simulate network delay
        try {
            Thread.sleep(100 + (long)(Math.random() * 200));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }

        // Simulate 90% success rate
        return Math.random() > 0.1;
    }

    public void retryFailedNotifications() {
        var failedNotifications = notificationRepository.findByStatusAndRetryCountLessThan(
                Notification.NotificationStatus.FAILED, 3);

        log.info("Found {} failed notifications to retry", failedNotifications.size());

        for (Notification notification : failedNotifications) {
            notification.setStatus(Notification.NotificationStatus.RETRYING);
            notification.setUpdatedAt(Instant.now());
            notificationRepository.save(notification);

            sendNotificationAsync(notification);
        }
    }
}
