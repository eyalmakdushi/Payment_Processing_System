package com.example.notification.service;

import com.example.notification.model.Notification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Service for generating notification content using templates.
 * 
 * This service creates personalized email and SMS content for different types of
 * payment notifications. It uses template-based content generation to ensure
 * consistent messaging across all notification channels.
 * 
 * Supported notification types:
 * - PAYMENT_COMPLETED: Sent to payment sender
 * - PAYMENT_RECEIVED: Sent to payment recipient  
 * - PAYMENT_FAILED: Sent when payment processing fails
 * - PAYMENT_CANCELLED: Sent when payment is cancelled
 * 
 * @author Notification Service Team
 * @version 1.0.0
 * @since 1.0.0
 */
@Service
@Slf4j
public class NotificationTemplateService {

    /**
     * Generates email content for the specified notification type.
     * 
     * @param type the notification type
     * @param data template data containing payment and account information
     * @return formatted email content
     */
    public String generateEmailContent(Notification.NotificationType type, Map<String, Object> data) {
        return switch (type) {
            case PAYMENT_COMPLETED -> generatePaymentCompletedEmail(data);
            case PAYMENT_RECEIVED -> generatePaymentReceivedEmail(data);
            case PAYMENT_FAILED -> generatePaymentFailedEmail(data);
            case PAYMENT_CANCELLED -> generatePaymentCancelledEmail(data);
        };
    }

    /**
     * Generates SMS content for the specified notification type.
     * 
     * @param type the notification type
     * @param data template data containing payment and account information
     * @return formatted SMS content (shortened for SMS limits)
     */
    public String generateSmsContent(Notification.NotificationType type, Map<String, Object> data) {
        return switch (type) {
            case PAYMENT_COMPLETED -> generatePaymentCompletedSms(data);
            case PAYMENT_RECEIVED -> generatePaymentReceivedSms(data);
            case PAYMENT_FAILED -> generatePaymentFailedSms(data);
            case PAYMENT_CANCELLED -> generatePaymentCancelledSms(data);
        };
    }

    public String generateEmailSubject(Notification.NotificationType type, Map<String, Object> data) {
        return switch (type) {
            case PAYMENT_COMPLETED -> "Payment Completed Successfully";
            case PAYMENT_RECEIVED -> "Payment Received";
            case PAYMENT_FAILED -> "Payment Failed";
            case PAYMENT_CANCELLED -> "Payment Cancelled";
        };
    }

    private String generatePaymentCompletedEmail(Map<String, Object> data) {
        String accountHolderName = (String) data.get("accountHolderName");
        BigDecimal amount = (BigDecimal) data.get("amount");
        String currency = (String) data.get("currency");
        String destinationName = (String) data.get("destinationAccountHolderName");
        BigDecimal balanceAfter = (BigDecimal) data.get("sourceBalanceAfter");
        String paymentId = (String) data.get("paymentId");

        return String.format("""
                Dear %s,
                
                Your payment of %s %s to %s has been completed successfully.
                
                Payment Details:
                - Transaction ID: %s
                - Amount: %s %s
                - Recipient: %s
                - Your Balance: %s %s
                
                Thank you for using our payment service.
                
                Best regards,
                Payment Team
                """, 
                accountHolderName, currency, amount, destinationName, 
                paymentId, currency, amount, destinationName, currency, balanceAfter);
    }

    private String generatePaymentReceivedEmail(Map<String, Object> data) {
        String accountHolderName = (String) data.get("accountHolderName");
        BigDecimal amount = (BigDecimal) data.get("amount");
        String currency = (String) data.get("currency");
        String sourceName = (String) data.get("sourceAccountHolderName");
        BigDecimal balanceAfter = (BigDecimal) data.get("destinationBalanceAfter");
        String paymentId = (String) data.get("paymentId");

        return String.format("""
                Dear %s,
                
                You have received a payment of %s %s from %s.
                
                Payment Details:
                - Transaction ID: %s
                - Amount: %s %s
                - Sender: %s
                - Your Balance: %s %s
                
                Thank you for using our payment service.
                
                Best regards,
                Payment Team
                """, 
                accountHolderName, currency, amount, sourceName, 
                paymentId, currency, amount, sourceName, currency, balanceAfter);
    }

    private String generatePaymentFailedEmail(Map<String, Object> data) {
        String accountHolderName = (String) data.get("accountHolderName");
        BigDecimal amount = (BigDecimal) data.get("amount");
        String currency = (String) data.get("currency");
        String failureReason = (String) data.getOrDefault("failureReason", "Unknown error");

        return String.format("""
                Dear %s,
                
                Your payment of %s %s has failed.
                
                Failure Details:
                - Amount: %s %s
                - Reason: %s
                
                Please try again or contact support if the problem persists.
                
                Best regards,
                Payment Team
                """, 
                accountHolderName, currency, amount, currency, amount, failureReason);
    }

    private String generatePaymentCancelledEmail(Map<String, Object> data) {
        String accountHolderName = (String) data.get("accountHolderName");
        BigDecimal amount = (BigDecimal) data.get("amount");
        String currency = (String) data.get("currency");
        String paymentId = (String) data.get("paymentId");

        return String.format("""
                Dear %s,
                
                Your payment has been cancelled.
                
                Payment Details:
                - Transaction ID: %s
                - Amount: %s %s
                
                The funds have been returned to your account.
                
                Best regards,
                Payment Team
                """, 
                accountHolderName, paymentId, currency, amount);
    }

    private String generatePaymentCompletedSms(Map<String, Object> data) {
        BigDecimal amount = (BigDecimal) data.get("amount");
        String currency = (String) data.get("currency");
        String destinationName = (String) data.get("destinationAccountHolderName");
        BigDecimal balanceAfter = (BigDecimal) data.get("sourceBalanceAfter");

        return String.format("Payment of %s %s to %s completed. Balance: %s %s.", 
                currency, amount, destinationName, currency, balanceAfter);
    }

    private String generatePaymentReceivedSms(Map<String, Object> data) {
        BigDecimal amount = (BigDecimal) data.get("amount");
        String currency = (String) data.get("currency");
        String sourceName = (String) data.get("sourceAccountHolderName");
        BigDecimal balanceAfter = (BigDecimal) data.get("destinationBalanceAfter");

        return String.format("Received %s %s from %s. Balance: %s %s.", 
                currency, amount, sourceName, currency, balanceAfter);
    }

    private String generatePaymentFailedSms(Map<String, Object> data) {
        BigDecimal amount = (BigDecimal) data.get("amount");
        String currency = (String) data.get("currency");
        String failureReason = (String) data.getOrDefault("failureReason", "Unknown error");

        return String.format("Payment of %s %s failed. Reason: %s.", 
                currency, amount, failureReason);
    }

    private String generatePaymentCancelledSms(Map<String, Object> data) {
        BigDecimal amount = (BigDecimal) data.get("amount");
        String currency = (String) data.get("currency");

        return String.format("Payment of %s %s cancelled. Funds returned.", 
                currency, amount);
    }
}
