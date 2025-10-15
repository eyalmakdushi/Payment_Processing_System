package com.example.notification.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Document(collection = "notifications")
public class Notification {
    @Id
    private String id;

    @Indexed
    private String paymentId;

    @Indexed
    private String accountId;

    private String recipientEmail;
    private String recipientPhone;
    private String recipientName;

    private NotificationType type;
    private NotificationChannel channel;
    private String subject;
    private String content;

    @Builder.Default
    private NotificationStatus status = NotificationStatus.PENDING;

    private String failureReason;
    private Integer retryCount;

    @Builder.Default
    private Instant createdAt = Instant.now();

    private Instant sentAt;
    private Instant updatedAt;

    public enum NotificationType {
        PAYMENT_COMPLETED,
        PAYMENT_RECEIVED,
        PAYMENT_FAILED,
        PAYMENT_CANCELLED
    }

    public enum NotificationChannel {
        EMAIL,
        SMS
    }

    public enum NotificationStatus {
        PENDING,
        SENT,
        FAILED,
        RETRYING
    }
}
