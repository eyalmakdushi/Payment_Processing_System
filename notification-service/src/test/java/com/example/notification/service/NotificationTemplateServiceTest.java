package com.example.notification.service;

import com.example.notification.model.Notification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NotificationTemplateServiceTest {

    private NotificationTemplateService templateService;
    private Map<String, Object> baseData;

    @BeforeEach
    void setUp() {
        templateService = new NotificationTemplateService();
        baseData = new HashMap<>();
        baseData.put("accountHolderName", "John Doe");
        baseData.put("sourceAccountHolderName", "John Doe");
        baseData.put("destinationAccountHolderName", "Jane Smith");
        baseData.put("amount", new BigDecimal("100.50"));
        baseData.put("currency", "USD");
        baseData.put("sourceBalanceAfter", new BigDecimal("48500.00"));
        baseData.put("destinationBalanceAfter", new BigDecimal("11500.50"));
        baseData.put("paymentId", "PAY-123");
    }

    @Test
    void generateEmailSubject_returnsExpectedSubjects() {
        assertEquals("Payment Completed Successfully",
                templateService.generateEmailSubject(Notification.NotificationType.PAYMENT_COMPLETED, baseData));
        assertEquals("Payment Received",
                templateService.generateEmailSubject(Notification.NotificationType.PAYMENT_RECEIVED, baseData));
        assertEquals("Payment Failed",
                templateService.generateEmailSubject(Notification.NotificationType.PAYMENT_FAILED, baseData));
        assertEquals("Payment Cancelled",
                templateService.generateEmailSubject(Notification.NotificationType.PAYMENT_CANCELLED, baseData));
    }

    @Test
    void generateSmsContent_completed_containsKeyPhrases() {
        String sms = templateService.generateSmsContent(Notification.NotificationType.PAYMENT_COMPLETED, baseData);
        assertTrue(sms.contains("Payment of USD 100.50"));
        assertTrue(sms.contains("to Jane Smith"));
        assertTrue(sms.contains("Balance: USD 48500.00"));
    }

    @Test
    void generateEmailContent_received_containsKeyPhrases() {
        String email = templateService.generateEmailContent(Notification.NotificationType.PAYMENT_RECEIVED, baseData);
        assertTrue(email.contains("You have received a payment of USD 100.50"));
        assertTrue(email.contains("Sender: John Doe"));
        assertTrue(email.contains("Your Balance: USD 11500.50"));
        assertTrue(email.contains("Transaction ID: PAY-123"));
    }
}


