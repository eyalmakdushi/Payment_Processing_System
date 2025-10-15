package com.example.payment.kafka.publisher;

import com.example.payment.kafka.model.PaymentCancelledEvent;
import com.example.payment.kafka.model.PaymentCompletedEvent;
import com.example.payment.kafka.model.PaymentEvent;
import com.example.payment.kafka.model.PaymentFailedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Asynchronous Kafka publisher for payment domain events.
 *
 * Publishes events with retry and backoff, using Java 21 virtual threads
 * to avoid blocking. Ensures ordering by key (paymentId) when using the
 * default Kafka partitioner.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventPublisher {

    public static final String PAYMENT_COMPLETED_TOPIC = "payment.completed";
    public static final String PAYMENT_FAILED_TOPIC = "payment.failed";
    public static final String PAYMENT_CANCELLED_TOPIC = "payment.cancelled";
    
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final Duration RETRY_DELAY = Duration.ofSeconds(2);
    
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ScheduledExecutorService retryExecutor = Executors.newScheduledThreadPool(2);

    /**
     * Publish a PAYMENT_COMPLETED event.
     */
    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        publishEventAsync(PAYMENT_COMPLETED_TOPIC, event, "PaymentCompleted");
    }

    /**
     * Publish a PAYMENT_FAILED event.
     */
    public void publishPaymentFailed(PaymentFailedEvent event) {
        publishEventAsync(PAYMENT_FAILED_TOPIC, event, "PaymentFailed");
    }

    /**
     * Publish a PAYMENT_CANCELLED event.
     */
    public void publishPaymentCancelled(PaymentCancelledEvent event) {
        publishEventAsync(PAYMENT_CANCELLED_TOPIC, event, "PaymentCancelled");
    }

    /**
     * Dispatch publish on a virtual thread.
     */
    private void publishEventAsync(String topic, PaymentEvent event, String eventType) {
        // Use Virtual Threads for async processing
        Thread.startVirtualThread(() -> {
            publishWithRetry(topic, event, eventType, 0);
        });
    }

    /**
     * Publish with bounded retries and linear backoff.
     */
    private void publishWithRetry(String topic, PaymentEvent event, String eventType, int attempt) {
        try {
            CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(topic, event.getPaymentId(), event);
            
            future.whenComplete((result, ex) -> {
                if (ex != null) {
                    handlePublishFailure(topic, event, eventType, attempt, ex);
                } else {
                    log.info("Successfully published {} event for payment {}", eventType, event.getPaymentId());
                    log.debug("Event published to topic {} with offset {}", topic, result.getRecordMetadata().offset());
                }
            });
            
        } catch (Exception e) {
            handlePublishFailure(topic, event, eventType, attempt, e);
        }
    }

    /**
     * Handle publish failure by scheduling a retry or recording a final failure.
     */
    private void handlePublishFailure(String topic, PaymentEvent event, String eventType, int attempt, Throwable ex) {
        if (attempt < MAX_RETRY_ATTEMPTS) {
            int nextAttempt = attempt + 1;
            long delayMs = RETRY_DELAY.toMillis() * nextAttempt; // Exponential backoff
            
            log.warn("Failed to publish {} event for payment {} (attempt {}/{}). Retrying in {}ms", 
                    eventType, event.getPaymentId(), nextAttempt, MAX_RETRY_ATTEMPTS, delayMs, ex);
            
            retryExecutor.schedule(() -> {
                Thread.startVirtualThread(() -> publishWithRetry(topic, event, eventType, nextAttempt));
            }, delayMs, TimeUnit.MILLISECONDS);
            
        } else {
            log.error("Failed to publish {} event for payment {} after {} attempts. Giving up.", 
                    eventType, event.getPaymentId(), MAX_RETRY_ATTEMPTS, ex);
            
            // Could implement dead letter queue or alert mechanism here
            handleFinalFailure(event, eventType, ex);
        }
    }

    /**
     * Handle terminal publish failure (hook for DLQ/alerts in production).
     */
    private void handleFinalFailure(PaymentEvent event, String eventType, Throwable ex) {
        // Log critical failure for monitoring/alerting
        log.error("CRITICAL: {} event publishing failed permanently for payment {}. Manual intervention may be required.", 
                eventType, event.getPaymentId(), ex);
        
        // In a production system, you might:
        // 1. Send to a dead letter queue
        // 2. Store in a retry table for later processing
        // 3. Send an alert to operations team
        // 4. Update payment status to indicate event publishing failure
    }

    /**
     * Gracefully stop retry executors.
     */
    public void shutdown() {
        retryExecutor.shutdown();
        try {
            if (!retryExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                retryExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            retryExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
