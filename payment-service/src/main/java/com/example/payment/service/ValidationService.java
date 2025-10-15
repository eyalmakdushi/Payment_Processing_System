package com.example.payment.service;

import com.example.payment.advice.*;
import com.example.payment.model.Account;
import com.example.payment.model.PaymentRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Service responsible for validating payment requests according to business rules.
 * Implements comprehensive validation including currency, account status, amounts, and business constraints.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ValidationService {

    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("USD", "EUR", "GBP", "ILS");

    /**
     * Validates a payment request against all business rules.
     *
     * @param request            the payment request to validate
     * @param sourceAccount      the source account
     * @param destinationAccount the destination account
     * @throws BusinessException if any validation rule fails
     */
    public void validatePaymentRequest(PaymentRequest request, Account sourceAccount, Account destinationAccount) {
        log.debug("Validating payment request: sourceAccount={}, destinationAccount={}, amount={}, currency={}",
                request.getSourceAccountId(), request.getDestinationAccountId(),
                request.getAmount(), request.getCurrency());
        // Validate accounts exist (should be checked before calling this method)
        if (sourceAccount == null) {
            throw new AccountNotFoundException("Source account not found: " + request.getSourceAccountId());
        }

        if (destinationAccount == null) {
            throw new AccountNotFoundException("Destination account not found: " + request.getDestinationAccountId());
        }

        validateAmount(request.getAmount());

        validateCurrency(request.getCurrency());

        validateDifferentAccounts(request.getSourceAccountId(), request.getDestinationAccountId());

        validateAccountStatus(sourceAccount, "Source");
        validateAccountStatus(destinationAccount, "Destination");

        validateCurrencyMatch(request.getCurrency(), sourceAccount, destinationAccount);

        validateSufficientBalance(sourceAccount, request.getAmount());

        log.debug("Payment request validation completed successfully");
    }

    /**
     * Validates that the payment amount is positive.
     *
     * @param amount the amount
     * @throws BusinessException if amount is zero or negative
     */
    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Payment amount must be positive");
        }
    }

    /**
     * Validates that the currency is supported.
     *
     * @param currency the currency code
     * @throws UnsupportedCurrencyException if currency is not supported
     */
    private void validateCurrency(String currency) {
        if (currency == null || !SUPPORTED_CURRENCIES.contains(currency.toUpperCase())) {
            throw new UnsupportedCurrencyException("Unsupported currency: " + currency +
                    ". Supported currencies are: " + SUPPORTED_CURRENCIES);
        }
    }

    /**
     * Validates that source and destination accounts are different.
     *
     * @param sourceAccountId      the source account ID
     * @param destinationAccountId the destination account ID
     * @throws SameAccountException if accounts are the same
     */
    private void validateDifferentAccounts(String sourceAccountId, String destinationAccountId) {
        if (sourceAccountId.equals(destinationAccountId)) {
            throw new SameAccountException("Source and destination accounts cannot be the same");
        }
    }

    /**
     * Validates that an account has ACTIVE status.
     *
     * @param account     the account to validate
     * @param accountType the type of account (Source/Destination) for error messages
     * @throws AccountInactiveException if account is not active
     */
    private void validateAccountStatus(Account account, String accountType) {
        if (account.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new AccountInactiveException(accountType + " account is not active. Status: " + account.getStatus());
        }
    }

    /**
     * Validates that the request currency matches both account currencies.
     *
     * @param requestCurrency    the currency from the payment request
     * @param sourceAccount      the source account
     * @param destinationAccount the destination account
     * @throws CurrencyMismatchException if currencies don't match
     */
    private void validateCurrencyMatch(String requestCurrency, Account sourceAccount, Account destinationAccount) {
        if (!requestCurrency.equalsIgnoreCase(sourceAccount.getCurrency())) {
            throw new CurrencyMismatchException("Request currency " + requestCurrency +
                    " does not match source account currency " + sourceAccount.getCurrency());
        }

        if (!requestCurrency.equalsIgnoreCase(destinationAccount.getCurrency())) {
            throw new CurrencyMismatchException("Request currency " + requestCurrency +
                    " does not match destination account currency " + destinationAccount.getCurrency());
        }
    }

    /**
     * Validates that the source account has sufficient balance for the payment.
     *
     * @param sourceAccount the source account
     * @param amount        the payment amount
     * @throws InsufficientBalanceException if balance is insufficient
     */
    private void validateSufficientBalance(Account sourceAccount, BigDecimal amount) {
        if (sourceAccount.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance. Available: " +
                    sourceAccount.getBalance() + ", Required: " + amount);
        }
    }

    /**
     * Gets the set of supported currencies.
     *
     * @return set of supported currency codes
     */
    public Set<String> getSupportedCurrencies() {
        return SUPPORTED_CURRENCIES;
    }
}