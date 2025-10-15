package com.example.notification.service;

import com.example.notification.model.Notification;
import com.example.notification.model.NotificationResponse;
import com.example.notification.model.NotificationStatisticsResponse;
import com.example.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Core notification management and Kafka consumption service.
 *
 * Responsibilities:
 * - Consume payment events from Kafka and translate them to Notification entities
 * - Generate email/SMS content using NotificationTemplateService
 * - Persist and expose notifications and statistics via repository queries
 * - Handle transient errors with listener-level error handling (see KafkaConsumerConfig)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationTemplateService templateService;
    private final NotificationSenderService senderService;

    public NotificationResponse getNotificationById(String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + notificationId));

        return mapToResponse(notification);
    }

    public List<NotificationResponse> getNotificationsByPaymentId(String paymentId) {
        List<Notification> notifications = notificationRepository.findByPaymentId(paymentId);
        return notifications.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public Page<NotificationResponse> getNotificationsByAccountId(String accountId, int page, int size,
                                                                 String status, String channel, 
                                                                 String startDate, String endDate) {
        Pageable pageable = PageRequest.of(page, size);
        
        // This is a simplified implementation - in real scenario you'd have more complex filtering
        Page<Notification> notifications = notificationRepository.findByAccountId(accountId, pageable);
        
        return notifications.map(this::mapToResponse);
    }

    public NotificationStatisticsResponse getStatistics(String accountId, String period, String dateIso) {
        var today = (dateIso == null || dateIso.isBlank())
                ? java.time.LocalDate.now()
                : java.time.LocalDate.parse(dateIso);

        java.time.LocalDate start, endExclusive;
        switch (period.toUpperCase()) {
            case "DAILY" -> {
                start = today;
                endExclusive = today.plusDays(1);
            }
            case "WEEKLY" -> {
                var dow = today.getDayOfWeek().getValue();
                start = today.minusDays(dow - 1);
                endExclusive = start.plusWeeks(1);
            }
            case "MONTHLY" -> {
                start = today.withDayOfMonth(1);
                endExclusive = start.plusMonths(1);
            }
            default -> throw new RuntimeException("period must be DAILY/WEEKLY/MONTHLY");
        }

        var startTs = start.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        var endTs = endExclusive.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();

        var notifications = notificationRepository.findByAccountIdAndCreatedAtBetween(accountId, startTs, endTs);

        long total = notifications.size();
        long sent = notifications.stream().filter(n -> n.getStatus() == Notification.NotificationStatus.SENT).count();
        long failed = notifications.stream().filter(n -> n.getStatus() == Notification.NotificationStatus.FAILED).count();
        long email = notifications.stream().filter(n -> n.getChannel() == Notification.NotificationChannel.EMAIL).count();
        long sms = notifications.stream().filter(n -> n.getChannel() == Notification.NotificationChannel.SMS).count();

        return NotificationStatisticsResponse.builder()
                .accountId(accountId)
                .period(period.toUpperCase())
                .periodStart(startTs)
                .periodEnd(endTs)
                .totalNotifications(total)
                .sentNotifications(sent)
                .failedNotifications(failed)
                .emailNotifications(email)
                .smsNotifications(sms)
                .build();
    }

    public NotificationResponse resendNotification(String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + notificationId));

        if (notification.getStatus() != Notification.NotificationStatus.FAILED) {
            throw new RuntimeException("Only failed notifications can be resent");
        }

        // Reset status and increment retry count
        notification.setStatus(Notification.NotificationStatus.PENDING);
        notification.setRetryCount(notification.getRetryCount() != null ? notification.getRetryCount() + 1 : 1);
        notification.setUpdatedAt(Instant.now());

        notification = notificationRepository.save(notification);

        // Send notification asynchronously
        senderService.sendNotificationAsync(notification);

        return mapToResponse(notification);
    }

    public void processPaymentEvent(Object event) {
        // Legacy entrypoint (kept for compatibility)
        log.info("Processing payment event (legacy): {}", event);
    }

    /**
     * Kafka consumer for payment events. Consumes completed/failed/cancelled events
     * and creates corresponding notifications (email + sms) for sender/receiver.
     */
    @KafkaListener(topics = {"payment.completed", "payment.failed", "payment.cancelled"},
            groupId = "notification-service-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void onPaymentEvent(java.util.Map<String, Object> message) {
        try {
            String eventType = (String) message.getOrDefault("eventType", "");
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> payload = (message.get("payload") instanceof java.util.Map)
                    ? (java.util.Map<String, Object>) message.get("payload")
                    : message;

            String paymentId = (String) payload.get("paymentId");
            String sourceAccountId = (String) payload.get("sourceAccountId");
            String destinationAccountId = (String) payload.get("destinationAccountId");
            String sourceName = (String) payload.get("sourceAccountHolderName");
            String sourceEmail = (String) payload.get("sourceAccountHolderEmail");
            String sourcePhone = (String) payload.get("sourceAccountHolderPhone");
            String destinationName = (String) payload.getOrDefault("destinationAccountHolderName", "");
            String destinationEmail = (String) payload.getOrDefault("destinationAccountHolderEmail", "");
            java.math.BigDecimal amount = payload.get("amount") != null ? new java.math.BigDecimal(payload.get("amount").toString()) : java.math.BigDecimal.ZERO;
            String currency = (String) payload.getOrDefault("currency", "USD");
            String description = (String) payload.getOrDefault("description", "");
            java.math.BigDecimal sourceBalanceAfter = payload.get("sourceBalanceAfter") != null
                    ? new java.math.BigDecimal(payload.get("sourceBalanceAfter").toString()) : null;

            switch (eventType) {
                case "PAYMENT_COMPLETED" -> handlePaymentCompleted(paymentId, sourceAccountId, destinationAccountId,
                        sourceName, sourceEmail, sourcePhone, destinationName, destinationEmail,
                        amount, currency, description, sourceBalanceAfter);
                case "PAYMENT_FAILED" -> handlePaymentFailed(paymentId, sourceAccountId, sourceName, sourceEmail, sourcePhone, description);
                case "PAYMENT_CANCELLED" -> handlePaymentCancelled(paymentId, sourceAccountId, sourceName, sourceEmail, sourcePhone, description);
                default -> log.warn("Unhandled event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed processing payment event: {}", message, e);
            throw e; // delegate retry/DLQ to container error handler
        }
    }

    private void handlePaymentCompleted(String paymentId,
                                        String sourceAccountId,
                                        String destinationAccountId,
                                        String sourceName,
                                        String sourceEmail,
                                        String sourcePhone,
                                        String destinationName,
                                        String destinationEmail,
                                        java.math.BigDecimal amount,
                                        String currency,
                                        String description,
                                        java.math.BigDecimal sourceBalanceAfter) {
        // Prepare data map for templates
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("accountHolderName", sourceName);
        data.put("destinationAccountHolderName", destinationName);
        data.put("amount", amount);
        data.put("currency", currency);
        data.put("paymentId", paymentId);
        data.put("sourceBalanceAfter", sourceBalanceAfter);

        // Sender - EMAIL
        String emailSubject = templateService.generateEmailSubject(Notification.NotificationType.PAYMENT_COMPLETED, data);
        String emailContent = templateService.generateEmailContent(Notification.NotificationType.PAYMENT_COMPLETED, data);
        Notification emailSender = Notification.builder()
                .paymentId(paymentId)
                .accountId(sourceAccountId)
                .recipientEmail(sourceEmail)
                .recipientName(sourceName)
                .type(Notification.NotificationType.PAYMENT_COMPLETED)
                .channel(Notification.NotificationChannel.EMAIL)
                .subject(emailSubject)
                .content(emailContent)
                .createdAt(Instant.now())
                .build();
        notificationRepository.save(emailSender);
        senderService.sendNotificationAsync(emailSender);

        // Sender - SMS
        String smsContent = templateService.generateSmsContent(Notification.NotificationType.PAYMENT_COMPLETED, data);
        Notification smsSender = Notification.builder()
                .paymentId(paymentId)
                .accountId(sourceAccountId)
                .recipientPhone(sourcePhone)
                .recipientName(sourceName)
                .type(Notification.NotificationType.PAYMENT_COMPLETED)
                .channel(Notification.NotificationChannel.SMS)
                .content(smsContent)
                .createdAt(Instant.now())
                .build();
        notificationRepository.save(smsSender);
        senderService.sendNotificationAsync(smsSender);

        // Recipient - EMAIL
        if (destinationAccountId != null && destinationEmail != null && !destinationEmail.isBlank()) {
            java.util.Map<String, Object> dataRecipient = new java.util.HashMap<>();
            dataRecipient.put("accountHolderName", destinationName);
            dataRecipient.put("sourceAccountHolderName", sourceName);
            dataRecipient.put("amount", amount);
            dataRecipient.put("currency", currency);
            dataRecipient.put("paymentId", paymentId);
            String emailRecipientSubject = templateService.generateEmailSubject(Notification.NotificationType.PAYMENT_RECEIVED, dataRecipient);
            String emailRecipientContent = templateService.generateEmailContent(Notification.NotificationType.PAYMENT_RECEIVED, dataRecipient);
            Notification emailRecipient = Notification.builder()
                    .paymentId(paymentId)
                    .accountId(destinationAccountId)
                    .recipientEmail(destinationEmail)
                    .recipientName(destinationName)
                    .type(Notification.NotificationType.PAYMENT_RECEIVED)
                    .channel(Notification.NotificationChannel.EMAIL)
                    .subject(emailRecipientSubject)
                    .content(emailRecipientContent)
                    .createdAt(Instant.now())
                    .build();
            notificationRepository.save(emailRecipient);
            senderService.sendNotificationAsync(emailRecipient);
        }
    }

    private void handlePaymentFailed(String paymentId,
                                     String accountId,
                                     String name,
                                     String email,
                                     String phone,
                                     String reason) {
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("accountHolderName", name);
        data.put("amount", java.math.BigDecimal.ZERO);
        data.put("currency", "USD");
        data.put("failureReason", reason);
        String subject = templateService.generateEmailSubject(Notification.NotificationType.PAYMENT_FAILED, data);
        String content = templateService.generateEmailContent(Notification.NotificationType.PAYMENT_FAILED, data);
        Notification emailN = Notification.builder()
                .paymentId(paymentId)
                .accountId(accountId)
                .recipientEmail(email)
                .recipientName(name)
                .type(Notification.NotificationType.PAYMENT_FAILED)
                .channel(Notification.NotificationChannel.EMAIL)
                .subject(subject)
                .content(content)
                .createdAt(Instant.now())
                .build();
        notificationRepository.save(emailN);
        senderService.sendNotificationAsync(emailN);

        String smsContent = templateService.generateSmsContent(Notification.NotificationType.PAYMENT_FAILED, data);
        Notification sms = Notification.builder()
                .paymentId(paymentId)
                .accountId(accountId)
                .recipientPhone(phone)
                .recipientName(name)
                .type(Notification.NotificationType.PAYMENT_FAILED)
                .channel(Notification.NotificationChannel.SMS)
                .content(smsContent)
                .createdAt(Instant.now())
                .build();
        notificationRepository.save(sms);
        senderService.sendNotificationAsync(sms);
    }

    private void handlePaymentCancelled(String paymentId,
                                        String accountId,
                                        String name,
                                        String email,
                                        String phone,
                                        String reason) {
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("accountHolderName", name);
        data.put("amount", java.math.BigDecimal.ZERO);
        data.put("currency", "USD");
        String subject = templateService.generateEmailSubject(Notification.NotificationType.PAYMENT_CANCELLED, data);
        String content = templateService.generateEmailContent(Notification.NotificationType.PAYMENT_CANCELLED, data);
        Notification emailN = Notification.builder()
                .paymentId(paymentId)
                .accountId(accountId)
                .recipientEmail(email)
                .recipientName(name)
                .type(Notification.NotificationType.PAYMENT_CANCELLED)
                .channel(Notification.NotificationChannel.EMAIL)
                .subject(subject)
                .content(content)
                .createdAt(Instant.now())
                .build();
        notificationRepository.save(emailN);
        senderService.sendNotificationAsync(emailN);

        String smsContent = templateService.generateSmsContent(Notification.NotificationType.PAYMENT_CANCELLED, data);
        Notification smsN = Notification.builder()
                .paymentId(paymentId)
                .accountId(accountId)
                .recipientPhone(phone)
                .recipientName(name)
                .type(Notification.NotificationType.PAYMENT_CANCELLED)
                .channel(Notification.NotificationChannel.SMS)
                .content(smsContent)
                .createdAt(Instant.now())
                .build();
        notificationRepository.save(smsN);
        senderService.sendNotificationAsync(smsN);
    }


    private NotificationResponse mapToResponse(Notification notification) {
        return NotificationResponse.builder()
                .notificationId(notification.getId())
                .paymentId(notification.getPaymentId())
                .accountId(notification.getAccountId())
                .recipientEmail(notification.getRecipientEmail())
                .recipientPhone(notification.getRecipientPhone())
                .recipientName(notification.getRecipientName())
                .type(notification.getType() != null ? notification.getType().name() : null)
                .channel(notification.getChannel() != null ? notification.getChannel().name() : null)
                .subject(notification.getSubject())
                .content(notification.getContent())
                .status(notification.getStatus() != null ? notification.getStatus().name() : null)
                .failureReason(notification.getFailureReason())
                .retryCount(notification.getRetryCount())
                .createdAt(notification.getCreatedAt())
                .sentAt(notification.getSentAt())
                .updatedAt(notification.getUpdatedAt())
                .build();
    }
}
