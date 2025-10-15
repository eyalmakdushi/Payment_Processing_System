package com.example.payment.repository;

import com.example.payment.model.Payment;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.List;

/**
 * Repository interface for Payment entity operations.
 * 
 * This interface extends Spring Data MongoDB's MongoRepository to provide
 * standard CRUD operations and custom query methods for payment data.
 * 
 * Custom queries are optimized for common use cases like finding payments
 * by account and date range for statistics and reporting.
 * 
 * @author Payment Processing Team
 * @version 1.0.0
 * @since 1.0.0
 */
public interface PaymentRepository extends MongoRepository<Payment, String> {
    /**
     * Finds all payments for a specific account within a date range.
     * 
     * This query searches for payments where the account is either the source
     * or destination account, and the payment was created within the specified
     * time range. Used for account history and statistics calculations.
     * 
     * @param accountId the account ID to search for
     * @param start the start date (inclusive)
     * @param end the end date (exclusive)
     * @return list of payments matching the criteria
     */
    @Query("{ $and: [ " +
            "  { $or: [ { 'sourceAccountId': ?0 }, { 'destinationAccountId': ?0 } ] }, " +
            "  { 'createdAt': { $gte: ?1, $lt: ?2 } } " +
            "] }")
    List<Payment> findByAccountAndCreatedAtBetween(String accountId, Instant start, Instant end);
}
