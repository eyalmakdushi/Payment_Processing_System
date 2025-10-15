package com.example.notification.model;

import lombok.*;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {
    private String notificationId;
    private String paymentId;
    private String accountId;
    private String recipientEmail;
    private String recipientPhone;
    private String recipientName;
    private String type;
    private String channel;
    private String subject;
    private String content;
    private String status;
    private String failureReason;
    private Integer retryCount;
    private Instant createdAt;
    private Instant sentAt;
    private Instant updatedAt;
}
