package com.example.notification.model;

import lombok.Builder;
import lombok.Data;
import java.time.Instant;

@Data
@Builder
public class NotificationStatisticsResponse {
    private String accountId;
    private String period;         // DAILY / WEEKLY / MONTHLY
    private Instant periodStart;
    private Instant periodEnd;
    private long totalNotifications;
    private long sentNotifications;
    private long failedNotifications;
    private long emailNotifications;
    private long smsNotifications;
}
