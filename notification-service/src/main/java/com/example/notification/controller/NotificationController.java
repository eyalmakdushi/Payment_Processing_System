package com.example.notification.controller;

import com.example.notification.model.NotificationResponse;
import com.example.notification.model.NotificationStatisticsResponse;
import com.example.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/{notificationId}")
    public ResponseEntity<NotificationResponse> getNotificationById(@PathVariable String notificationId) {
        NotificationResponse response = notificationService.getNotificationById(notificationId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/payment/{paymentId}")
    public ResponseEntity<List<NotificationResponse>> getNotificationsByPaymentId(@PathVariable String paymentId) {
        List<NotificationResponse> response = notificationService.getNotificationsByPaymentId(paymentId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<Page<NotificationResponse>> getNotificationsByAccountId(
            @PathVariable String accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        Page<NotificationResponse> response = notificationService.getNotificationsByAccountId(
                accountId, page, size, status, channel, startDate, endDate);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/account/{accountId}/statistics")
    public ResponseEntity<NotificationStatisticsResponse> getStatistics(
            @PathVariable String accountId,
            @RequestParam(name = "period") String period,
            @RequestParam(name = "date", required = false) String dateIso
    ) {
        NotificationStatisticsResponse response = notificationService.getStatistics(accountId, period, dateIso);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{notificationId}/resend")
    public ResponseEntity<NotificationResponse> resendNotification(@PathVariable String notificationId) {
        NotificationResponse response = notificationService.resendNotification(notificationId);
        return ResponseEntity.ok(response);
    }
}
