package com.example.payment.service;

import com.example.payment.model.Account;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * Service for Redis cache operations including account caching, daily limits, and idempotency checking.
 * Implements caching strategies with appropriate TTL values for different data types.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CacheService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final @Qualifier("jsonStringRedisTemplate") StringRedisTemplate stringRedisTemplate;
    
    // Cache key prefixes
    private static final String ACCOUNT_KEY_PREFIX = "account:";
    private static final String ACCOUNT_BALANCE_KEY_PREFIX = "account_balance:";
    private static final String DAILY_TXN_COUNT_KEY_PREFIX = "daily_txn_count:";
    private static final String DAILY_TXN_AMOUNT_KEY_PREFIX = "daily_txn_amount:";
    private static final String IDEMPOTENCY_KEY_PREFIX = "idempotency:";
    
    // TTL values
    private static final long ACCOUNT_TTL_MINUTES = 5;
    private static final long BALANCE_TTL_MINUTES = 1; //todo-check if 30 seconds
    private static final long DAILY_COUNTER_TTL_HOURS = 25; // 25 hours to ensure next day reset
    private static final long IDEMPOTENCY_TTL_HOURS = 24;
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Get account from cache
     * @param accountId the account ID
     * @return cached account or null if not found
     */
    public Account getAccount(String accountId) {
        try {
            String key = ACCOUNT_KEY_PREFIX + accountId;
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof Account) {
                log.debug("Cache hit for account: {}", accountId);
                return (Account) cached;
            }
            log.debug("Cache miss for account: {}", accountId);
            return null;
        } catch (Exception e) {
            log.warn("Error getting account from cache: {}", accountId, e);
            return null;
        }
    }

    /**
     * Cache account data with TTL
     * @param account the account to cache
     */
    public void putAccount(Account account) {
        if (account == null || account.getId() == null) {
            return;
        }
        
        try {
            String key = ACCOUNT_KEY_PREFIX + account.getId();
            redisTemplate.opsForValue().set(key, account, ACCOUNT_TTL_MINUTES, TimeUnit.MINUTES);
            log.debug("Cached account: {}", account.getId());
        } catch (Exception e) {
            log.warn("Error caching account: {}", account.getId(), e);
        }
    }

    /**
     * Get cached account balance
     * @param accountId the account ID
     * @return cached balance or null if not found
     */
    public BigDecimal getAccountBalance(String accountId) {
        try {
            String key = ACCOUNT_BALANCE_KEY_PREFIX + accountId;
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof BigDecimal) {
                log.debug("Cache hit for balance: {}", accountId);
                return (BigDecimal) cached;
            }
            log.debug("Cache miss for balance: {}", accountId);
            return null;
        } catch (Exception e) {
            log.warn("Error getting balance from cache: {}", accountId, e);
            return null;
        }
    }

    /**
     * Cache account balance with TTL
     * @param accountId the account ID
     * @param balance the balance
     */
    public void putAccountBalance(String accountId, BigDecimal balance) {
        if (accountId == null || balance == null) {
            return;
        }
        
        try {
            String key = ACCOUNT_BALANCE_KEY_PREFIX + accountId;
            redisTemplate.opsForValue().set(key, balance, BALANCE_TTL_MINUTES, TimeUnit.MINUTES);
            log.debug("Cached balance for account: {}", accountId);
        } catch (Exception e) {
            log.warn("Error caching balance for account: {}", accountId, e);
        }
    }

    /**
     * Increment daily transaction counter atomically
     * @param accountId the account ID
     * @param counterType the type of counter ("count" or "amount")
     * @param incrementValue the value to increment by
     * @return the new counter value
     */
    public Long incrementDailyCounter(String accountId, String counterType, Long incrementValue) {
        if (accountId == null || counterType == null || incrementValue == null) {
            return 0L;
        }
        
        try {
            String date = LocalDate.now().format(DATE_FORMATTER);
            String key = getDailyCounterKey(counterType, accountId, date);
            
            // Atomic increment operation
            Long newValue = redisTemplate.opsForValue().increment(key, incrementValue);
            
            // Set TTL only if this is the first increment (value equals increment)
            if (newValue != null && newValue.equals(incrementValue)) {
                redisTemplate.expire(key, DAILY_COUNTER_TTL_HOURS, TimeUnit.HOURS);
            }
            
            log.debug("Incremented daily {} counter for account {}: {}", counterType, accountId, newValue);
            return newValue;
        } catch (Exception e) {
            log.warn("Error incrementing daily counter for account: {}", accountId, e);
            return 0L;
        }
    }

    /**
     * Get current daily transaction count
     * @param accountId the account ID
     * @return current daily transaction count
     */
    public Long getDailyTransactionCount(String accountId) {
        return getDailyCounterValue(accountId, "count");
    }

    /**
     * Get current daily transaction amount
     * @param accountId the account ID
     * @return current daily transaction amount in cents
     */
    public Long getDailyTransactionAmount(String accountId) {
        return getDailyCounterValue(accountId, "amount");
    }

    /**
     * Check if a reference key exists for idempotency (atomic operation)
     * @param reference the reference key
     * @return true if reference was successfully set (first time), false if already exists
     */
    public boolean checkIdempotency(String reference) {
        if (reference == null || reference.trim().isEmpty()) {
            return true; // Allow if no reference provided
        }
        
        try {
            String key = IDEMPOTENCY_KEY_PREFIX + reference;
            // SET NX operation - sets only if key doesn't exist
            Boolean wasSet = redisTemplate.opsForValue().setIfAbsent(key, "1", IDEMPOTENCY_TTL_HOURS, TimeUnit.HOURS);
            
            boolean isFirstTime = Boolean.TRUE.equals(wasSet);
            log.debug("Idempotency check for reference {}: {}", reference, isFirstTime ? "first time" : "duplicate");
            return isFirstTime;
        } catch (Exception e) {
            log.warn("Error checking idempotency for reference: {}", reference, e);
            // In case of error, allow the operation to proceed
            return true;
        }
    }

    /**
     * Remove account from cache (for cache invalidation)
     * @param accountId the account ID
     */
    public void evictAccount(String accountId) {
        if (accountId == null) {
            return;
        }
        
        try {
            String accountKey = ACCOUNT_KEY_PREFIX + accountId;
            String balanceKey = ACCOUNT_BALANCE_KEY_PREFIX + accountId;
            
            redisTemplate.delete(accountKey);
            redisTemplate.delete(balanceKey);
            
            log.debug("Evicted account from cache: {}", accountId);
        } catch (Exception e) {
            log.warn("Error evicting account from cache: {}", accountId, e);
        }
    }

    /**
     * Get daily counter value
     * @param accountId the account ID
     * @param counterType the counter type ("count" or "amount")
     * @return current counter value or 0 if not found
     */
    private Long getDailyCounterValue(String accountId, String counterType) {
        if (accountId == null || counterType == null) {
            return 0L;
        }
        
        try {
            String date = LocalDate.now().format(DATE_FORMATTER);
            String key = getDailyCounterKey(counterType, accountId, date);
            
            Object value = redisTemplate.opsForValue().get(key);
            if (value instanceof Number) {
                return ((Number) value).longValue();
            }
            return 0L;
        } catch (Exception e) {
            log.warn("Error getting daily counter for account: {}", accountId, e);
            return 0L;
        }
    }

    /**
     * Generate daily counter key
     * @param counterType the counter type
     * @param accountId the account ID
     * @param date the date string
     * @return formatted key
     */
    private String getDailyCounterKey(String counterType, String accountId, String date) {
        return switch (counterType) {
            case "count" -> DAILY_TXN_COUNT_KEY_PREFIX + accountId + ":" + date;
            case "amount" -> DAILY_TXN_AMOUNT_KEY_PREFIX + accountId + ":" + date;
            default -> throw new IllegalArgumentException("Invalid counter type: " + counterType);
        };
    }
}