package com.example.payment.service;

import com.example.payment.advice.BusinessException;
import com.example.payment.model.Account;
import com.example.payment.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Service for account management with Redis caching integration.
 * Implements cache-aside pattern for optimal performance.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final CacheService cacheService;

    /**
     * Get account by ID using cache-aside pattern
     * @param id the account ID
     * @return the account
     * @throws BusinessException if account not found
     */
    public Account getAccount(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new BusinessException("ACCOUNT_NOT_FOUND");
        }

        // Try cache first (cache-aside pattern)
        Account cachedAccount = cacheService.getAccount(id);
        if (cachedAccount != null) {
            log.debug("Account retrieved from cache: {}", id);
            return cachedAccount;
        }

        // Cache miss - load from database
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new BusinessException("ACCOUNT_NOT_FOUND"));

        // Cache the result
        cacheService.putAccount(account);
        log.debug("Account loaded from database and cached: {}", id);
        
        return account;
    }

    public Account save(Account a) {
        return accountRepository.save(a);
    }

    /**
     * Update account balance atomically and refresh cache
     * @param accountId the account ID
     * @param amount the amount to add/subtract (can be negative)
     * @return the updated account
     * @throws BusinessException if account not found or insufficient balance
     */
    @Transactional
    public Account updateAccountBalance(String accountId, BigDecimal amount) {
        if (accountId == null || amount == null) {
            throw new BusinessException("INVALID_PARAMETERS");
        }

        // Get current account
        Account account = getAccount(accountId);
        
        // Calculate new balance
        BigDecimal newBalance = account.getBalance().add(amount);
        if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("INSUFFICIENT_BALANCE");
        }

        // Update balance
        account.setBalance(newBalance);
        Account updatedAccount = accountRepository.save(account);

        // Refresh cache with updated account
        cacheService.putAccount(updatedAccount);
        cacheService.putAccountBalance(accountId, newBalance);
        
        log.debug("Updated balance for account {}: {} -> {}", accountId, 
                 account.getBalance().subtract(amount), newBalance);
        
        return updatedAccount;
    }

    /**
     * Validate accounts for payment processing
     * Checks account existence, status, and currency compatibility
     * @param sourceAccountId the source account ID
     * @param destinationAccountId the destination account ID
     * @param currency the payment currency
     * @throws BusinessException if validation fails
     */
    public void validateAccountsForPayment(String sourceAccountId, String destinationAccountId, String currency) {
        if (sourceAccountId == null || destinationAccountId == null || currency == null) {
            throw new BusinessException("INVALID_PARAMETERS");
        }

        // Check if source and destination are the same
        if (sourceAccountId.equals(destinationAccountId)) {
            throw new BusinessException("SAME_ACCOUNT");
        }

        // Get and validate source account
        Account sourceAccount = getAccount(sourceAccountId);
        validateAccountStatus(sourceAccount, "source");
        validateAccountCurrency(sourceAccount, currency, "source");

        // Get and validate destination account
        Account destinationAccount = getAccount(destinationAccountId);
        validateAccountStatus(destinationAccount, "destination");
        validateAccountCurrency(destinationAccount, currency, "destination");

        log.debug("Account validation successful for payment: {} -> {} ({})", 
                 sourceAccountId, destinationAccountId, currency);
    }

    /**
     * Get all accounts (for admin purposes)
     * @return list of all accounts
     */
    public List<Account> findAll() {
        return accountRepository.findAll();
    }

    /**
     * Save account and refresh cache
     * @param account the account to save
     * @return the saved account
     */
    //todo-
//The @Transactional annotation in Spring Boot is used to define a transactional boundary for a method or class, ensuring that operations within the annotated scope are executed as a single unit of work. This mechanism maintains data consistency by either committing all changes upon successful completion or rolling back all changes if any operation within the transaction fails. It is a core part of Spring's declarative transaction management framework, commonly used with databases but also applicable to other transactional resources. 
    @Transactional
    public Account saveAndRefreshCache(Account account) {
        Account savedAccount = accountRepository.save(account);
        
        // Refresh cache
        if (savedAccount.getId() != null) {
            cacheService.putAccount(savedAccount);
            cacheService.putAccountBalance(savedAccount.getId(), savedAccount.getBalance());
        }
        
        return savedAccount;
    }

    /**
     * Validate account status for payment processing
     * @param account the account to validate
     * @param accountType the type of account (source/destination) for error messages
     * @throws BusinessException if account status is not ACTIVE
     */
    private void validateAccountStatus(Account account, String accountType) {
        if (account.getStatus() != Account.AccountStatus.ACTIVE) {
            String errorCode = switch (account.getStatus()) {
                case FROZEN -> "ACCOUNT_FROZEN";
                case CLOSED -> "ACCOUNT_CLOSED";
                case INACTIVE -> "ACCOUNT_INACTIVE";
                default -> "ACCOUNT_INACTIVE";
            };
            throw new BusinessException(errorCode);
        }
    }

    /**
     * Validate account currency matches payment currency
     * @param account the account to validate
     * @param paymentCurrency the payment currency
     * @param accountType the type of account (source/destination) for error messages
     * @throws BusinessException if currencies don't match
     */
    private void validateAccountCurrency(Account account, String paymentCurrency, String accountType) {
        if (!paymentCurrency.equals(account.getCurrency())) {
            throw new BusinessException("CURRENCY_MISMATCH");
        }
    }


}
