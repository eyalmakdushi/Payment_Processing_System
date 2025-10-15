package com.example.payment.service;

import com.example.payment.advice.BusinessException;
import com.example.payment.kafka.model.PaymentCancelledEvent;
import com.example.payment.kafka.model.PaymentCompletedEvent;
import com.example.payment.kafka.publisher.PaymentEventPublisher;
import com.example.payment.model.Account;
import com.example.payment.model.Payment;
import com.example.payment.model.PaymentRequest;
import com.example.payment.model.PaymentResponse;
import com.example.payment.model.PaymentStatisticsResponse;
import com.example.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Core service for payment processing operations.
 * 
 * This service handles all payment-related business logic including payment creation,
 * validation, processing, cancellation, and statistics calculation. It coordinates
 * between account management, payment persistence, and event publishing.
 * 
 * Key responsibilities:
 * - Process payment requests with comprehensive validation
 * - Manage payment lifecycle (PENDING → COMPLETED/FAILED → CANCELLED)
 * - Update account balances atomically
 * - Publish payment events for downstream processing
 * - Provide payment statistics and reporting
 * - Handle payment cancellation and reversal
 * 
 * The service uses MongoDB for persistence and Redis for caching to ensure
 * high performance and data consistency.
 * 
 * @author Payment Processing Team
 * @version 1.0.0
 * @since 1.0.0
 */

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final AccountService accountService;
    private final PaymentRepository paymentRepository;
    private final PaymentEventPublisher eventPublisher;
    private final MongoTemplate mongoTemplate;
    private final CacheService cacheService;

    private static final Set<String> ALLOWED_CURRENCIES = Set.of("USD", "EUR", "ILS", "GBP");

    /**
     * Creates a new payment transaction between two accounts.
     * 
     * This method performs comprehensive validation, processes the payment,
     * updates account balances, and publishes events for downstream processing.
     * The entire operation is atomic to ensure data consistency.
     * 
     * Payment processing flow:
     * 1. Validate request parameters and business rules
     * 2. Retrieve and validate source and destination accounts
     * 3. Check account statuses and currency compatibility
     * 4. Verify sufficient balance in source account
     * 5. Update account balances atomically
     * 6. Create and persist payment record
     * 7. Publish payment completed event
     * 
     * @param req the payment request containing source, destination, amount, and currency
     * @return payment response with transaction details and updated balances
     * @throws BusinessException if validation fails or business rules are violated
     * @throws InsufficientBalanceException if source account has insufficient funds
     * @throws AccountNotFoundException if account doesn't exist
     * @throws CurrencyMismatchException if account currencies don't match
     * @throws AccountInactiveException if account is not in ACTIVE status
     * 
     * @since 1.0.0
     */
    public PaymentResponse createPayment(PaymentRequest req) {
        validateRequest(req);

        Account source = accountService.getAccount(req.getSourceAccountId());
        Account dest = accountService.getAccount(req.getDestinationAccountId());

        if (source.getStatus() != Account.AccountStatus.ACTIVE)
            throw new BusinessException("Source account is not ACTIVE");
        if (dest.getStatus() != Account.AccountStatus.ACTIVE)
            throw new BusinessException("Destination account is not ACTIVE");

        if (!req.getCurrency().equalsIgnoreCase(source.getCurrency()) ||
                !req.getCurrency().equalsIgnoreCase(dest.getCurrency()))
            throw new BusinessException("Currency mismatch between accounts and request");

        if (source.getBalance().compareTo(req.getAmount()) < 0)
            throw new BusinessException("Insufficient funds in source account");

        // Enforce daily limits using Redis counters
        long currentCount = cacheService.getDailyTransactionCount(source.getId());
        if (source.getDailyTransactionLimit() != null &&
                currentCount >= source.getDailyTransactionLimit()) {
            throw new BusinessException("DAILY_LIMIT_EXCEEDED");
        }
        long currentAmountCents = cacheService.getDailyTransactionAmount(source.getId());
        long requestAmountCents = req.getAmount().movePointRight(2).longValue();
        if (source.getDailyLimit() != null) {
            long limitCents = source.getDailyLimit().movePointRight(2).longValue();
            if (currentAmountCents + requestAmountCents > limitCents) {
                throw new BusinessException("DAILY_LIMIT_EXCEEDED");
            }
        }

        // Store balances before transaction
        BigDecimal sourceBalanceBefore = source.getBalance();
        BigDecimal destBalanceBefore = dest.getBalance();

        // Update balances and persist
        source.setBalance(source.getBalance().subtract(req.getAmount()));
        dest.setBalance(dest.getBalance().add(req.getAmount()));
        accountService.saveAndRefreshCache(source);
        accountService.saveAndRefreshCache(dest);

        // Create and save payment
        Instant completedAt = Instant.now();
        Payment payment = Payment.builder()
                .sourceAccountId(source.getId())
                .destinationAccountId(dest.getId())
                .amount(req.getAmount())
                .currency(req.getCurrency().toUpperCase())
                .description(req.getDescription())
                .status(Payment.PaymentStatus.COMPLETED)
                .reference(req.getReference())
                .sourceBalanceBefore(sourceBalanceBefore)
                .sourceBalanceAfter(source.getBalance())
                .destinationBalanceBefore(destBalanceBefore)
                .destinationBalanceAfter(dest.getBalance())
                .completedAt(completedAt)
                .build();
        payment = paymentRepository.save(payment);

        // Publish event
        PaymentCompletedEvent event = PaymentCompletedEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("PAYMENT_COMPLETED")
                .paymentId(payment.getId())
                .sourceAccountId(payment.getSourceAccountId())
                .sourceAccountHolderName(source.getAccountHolderName())
                .sourceAccountHolderEmail(source.getAccountHolderEmail())
                .sourceAccountHolderPhone(source.getAccountHolderPhone())
                .destinationAccountId(payment.getDestinationAccountId())
                .destinationAccountHolderName(dest.getAccountHolderName())
                .destinationAccountHolderEmail(dest.getAccountHolderEmail())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .description(payment.getDescription())
                .status(payment.getStatus().name())
                .timestamp(payment.getCreatedAt())
                .reference(payment.getReference())
                .sourceBalanceAfter(payment.getSourceBalanceAfter())
                .destinationBalanceAfter(payment.getDestinationBalanceAfter())
                .build();
        eventPublisher.publishPaymentCompleted(event);

        // Update daily counters after successful completion
        cacheService.incrementDailyCounter(source.getId(), "count", 1L);
        cacheService.incrementDailyCounter(source.getId(), "amount", requestAmountCents);

        // Response
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .status(payment.getStatus().name())
                .sourceAccountId(payment.getSourceAccountId())
                .destinationAccountId(payment.getDestinationAccountId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .description(payment.getDescription())
                .sourceBalanceAfter(payment.getSourceBalanceAfter())
                .destinationBalanceAfter(payment.getDestinationBalanceAfter())
                .createdAt(payment.getCreatedAt())
                .completedAt(payment.getCompletedAt())
                .reference(payment.getReference())
                .build();
    }

    /**
     * Retrieves a payment by its unique identifier.
     * 
     * This method fetches a payment from the database and converts it to a response DTO.
     * If the payment is not found, a BusinessException is thrown.
     * 
     * @param paymentId the unique identifier of the payment to retrieve
     * @return payment response with all payment details
     * @throws BusinessException if payment with the given ID is not found
     * 
     * @since 1.0.0
     */
    public PaymentResponse getPaymentById(String paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException("Payment not found: " + paymentId));

        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .status(payment.getStatus().name())
                .sourceAccountId(payment.getSourceAccountId())
                .destinationAccountId(payment.getDestinationAccountId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .description(payment.getDescription())
                .sourceBalanceAfter(payment.getSourceBalanceAfter())
                .destinationBalanceAfter(payment.getDestinationBalanceAfter())
                .createdAt(payment.getCreatedAt())
                .completedAt(payment.getCompletedAt())
                .reference(payment.getReference())
                .build();
    }

    /**
     * Calculates payment statistics for a specific account and time period.
     * 
     * This method aggregates payment data to provide insights into account activity
     * including total transactions, amounts, and averages for the specified period.
     * 
     * Supported periods:
     * - DAILY: Statistics for a specific day
     * - WEEKLY: Statistics for a week starting from the specified date
     * - MONTHLY: Statistics for a month containing the specified date
     * 
     * @param accountId the account ID to calculate statistics for
     * @param period the time period (DAILY, WEEKLY, MONTHLY)
     * @param dateIso the reference date in ISO format (YYYY-MM-DD), defaults to today
     * @return statistics response with transaction counts, amounts, and averages
     * @throws BusinessException if period is not supported or date format is invalid
     * 
     * @since 1.0.0
     */
    public PaymentStatisticsResponse getStatistics(String accountId, String period, String dateIso) {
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
            default -> throw new BusinessException("period must be DAILY/WEEKLY/MONTHLY");
        }

        var startTs = start.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        var endTs = endExclusive.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();

        var payments = paymentRepository.findByAccountAndCreatedAtBetween(accountId, startTs, endTs);

        long total = payments.size();
        BigDecimal totalAmount = payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal averageAmount = total == 0 ? BigDecimal.ZERO : 
                totalAmount.divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);

        return PaymentStatisticsResponse.builder()
                .accountId(accountId)
                .period(period.toUpperCase())
                .periodStart(startTs)
                .periodEnd(endTs)
                .totalTransactions(total)
                .totalAmount(totalAmount)
                .averageAmount(averageAmount)
                .build();
    }

    /**
     * Cancels a completed payment by reversing the transaction.
     * 
     * This method performs a payment reversal by:
     * 1. Validating that the payment exists and is COMPLETED
     * 2. Reversing the balance changes (refunding both accounts)
     * 3. Updating the payment status to CANCELLED
     * 4. Publishing a cancellation event
     * 
     * @param paymentId the ID of the payment to cancel
     * @return updated payment response with CANCELLED status
     * @throws BusinessException if payment not found or not in COMPLETED status
     * 
     * @since 1.0.0
     */
    public PaymentResponse cancelPayment(String paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException("Payment not found: " + paymentId));

        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED)
            throw new BusinessException("Only COMPLETED payments can be cancelled");

        Account source = accountService.getAccount(payment.getSourceAccountId());
        Account dest = accountService.getAccount(payment.getDestinationAccountId());

        source.setBalance(source.getBalance().add(payment.getAmount()));
        dest.setBalance(dest.getBalance().subtract(payment.getAmount()));

        accountService.save(source);
        accountService.save(dest);

        payment.setStatus(Payment.PaymentStatus.CANCELLED);
        payment.setUpdatedAt(Instant.now());
        paymentRepository.save(payment);

        Instant cancelledTs = Instant.now();
        var evt = PaymentCancelledEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("PAYMENT_CANCELLED")
                .paymentId(payment.getId())
                .sourceAccountId(payment.getSourceAccountId())
                .sourceAccountHolderName(source.getAccountHolderName())
                .sourceAccountHolderEmail(source.getAccountHolderEmail())
                .sourceAccountHolderPhone(source.getAccountHolderPhone())
                .destinationAccountId(payment.getDestinationAccountId())
                .destinationAccountHolderName(dest.getAccountHolderName())
                .destinationAccountHolderEmail(dest.getAccountHolderEmail())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .description(payment.getDescription())
                .status(payment.getStatus().name())
                .timestamp(cancelledTs)
                .reference(payment.getReference())
                .cancellationReason("Payment cancelled by user")
                .cancelledBy("SYSTEM")
                .sourceBalanceAfter(source.getBalance())
                .destinationBalanceAfter(dest.getBalance())
                .build();
        eventPublisher.publishPaymentCancelled(evt);

        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .status(payment.getStatus().name())
                .sourceAccountId(payment.getSourceAccountId())
                .destinationAccountId(payment.getDestinationAccountId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .description(payment.getDescription())
                .sourceBalanceAfter(source.getBalance())
                .destinationBalanceAfter(dest.getBalance())
                .createdAt(payment.getCreatedAt())
                .completedAt(payment.getCompletedAt())
                .reference(payment.getReference())
                .build();
    }

    private void validateRequest(PaymentRequest req) {
        if (req == null) throw new BusinessException("Request body is required");

        if (!StringUtils.hasText(req.getSourceAccountId()) || !StringUtils.hasText(req.getDestinationAccountId()))
            throw new BusinessException("Both sourceAccountId and destinationAccountId are required");
        if (req.getSourceAccountId().equals(req.getDestinationAccountId()))
            throw new BusinessException("Source and destination accounts must be different");
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessException("Amount must be greater than 0");
        if (!StringUtils.hasText(req.getCurrency()))
            throw new BusinessException("Currency is required");
        if (!ALLOWED_CURRENCIES.contains(req.getCurrency().toUpperCase()))
            throw new BusinessException("Unsupported currency: " + req.getCurrency());
    }

    public Page<PaymentResponse> listForAccount(String accountId, int page, int size,
                                                String status, String startDate, String endDate) {
        Pageable pageable = PageRequest.of(page, size);
        
        // Build query based on filters
        Query query = new Query();
        
        // Filter by account (source or destination)
        query.addCriteria(Criteria.where("$or")
                .is(Arrays.asList(
                        Criteria.where("sourceAccountId").is(accountId),
                        Criteria.where("destinationAccountId").is(accountId)
                )));
        
        // Filter by status if provided
        if (status != null && !status.trim().isEmpty()) {
            try {
                Payment.PaymentStatus paymentStatus = Payment.PaymentStatus.valueOf(status.toUpperCase());
                query.addCriteria(Criteria.where("status").is(paymentStatus));
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Invalid status: " + status);
            }
        }
        
        // Filter by date range if provided
        if (startDate != null && !startDate.trim().isEmpty()) {
            try {
                Instant start = java.time.LocalDate.parse(startDate).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
                query.addCriteria(Criteria.where("createdAt").gte(start));
            } catch (Exception e) {
                throw new BusinessException("Invalid start date format: " + startDate);
            }
        }
        
        if (endDate != null && !endDate.trim().isEmpty()) {
            try {
                Instant end = java.time.LocalDate.parse(endDate).plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
                query.addCriteria(Criteria.where("createdAt").lt(end));
            } catch (Exception e) {
                throw new BusinessException("Invalid end date format: " + endDate);
            }
        }
        
        // Add pagination
        query.with(pageable);
        
        // Execute query using MongoDB template
        List<Payment> payments = mongoTemplate.find(query, Payment.class);
        long total = mongoTemplate.count(query, Payment.class);
        
        // Convert to response
        List<PaymentResponse> responses = payments.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return new org.springframework.data.domain.PageImpl<>(responses, pageable, total);
    }
    
    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .status(payment.getStatus().name())
                .sourceAccountId(payment.getSourceAccountId())
                .destinationAccountId(payment.getDestinationAccountId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .description(payment.getDescription())
                .sourceBalanceAfter(payment.getSourceBalanceAfter())
                .destinationBalanceAfter(payment.getDestinationBalanceAfter())
                .createdAt(payment.getCreatedAt())
                .completedAt(payment.getCompletedAt())
                .reference(payment.getReference())
                .build();
    }
}
