package com.example.payment.service;

import com.example.payment.advice.BusinessException;
import com.example.payment.model.Account;
import com.example.payment.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CacheService cacheService;

    @InjectMocks
    private AccountService accountService;

    private Account activeUsd;

    @BeforeEach
    void setUp() {
        activeUsd = Account.builder()
                .id("A1")
                .accountNumber("123")
                .accountHolderName("John")
                .currency("USD")
                .status(Account.AccountStatus.ACTIVE)
                .balance(new BigDecimal("100.00"))
                .build();
    }

    @Test
    void getAccount_cacheHit_returnsCached() {
        when(cacheService.getAccount("A1")).thenReturn(activeUsd);

        Account result = accountService.getAccount("A1");

        assertEquals("A1", result.getId());
        verify(cacheService, times(1)).getAccount("A1");
        verifyNoInteractions(accountRepository);
    }

    @Test
    void getAccount_cacheMiss_loadsAndCaches() {
        when(cacheService.getAccount("A1")).thenReturn(null);
        when(accountRepository.findById("A1")).thenReturn(Optional.of(activeUsd));

        Account result = accountService.getAccount("A1");

        assertEquals("A1", result.getId());
        verify(accountRepository).findById("A1");
        verify(cacheService).putAccount(activeUsd);
    }

    @Test
    void updateAccountBalance_increasesBalance_andRefreshesCache() {
        when(cacheService.getAccount("A1")).thenReturn(activeUsd);
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account updated = accountService.updateAccountBalance("A1", new BigDecimal("25.00"));

        assertEquals(new BigDecimal("125.00"), updated.getBalance());
        verify(cacheService).putAccount(updated);
        verify(cacheService).putAccountBalance("A1", new BigDecimal("125.00"));
    }

    @Test
    void updateAccountBalance_insufficient_throws() {
        when(cacheService.getAccount("A1")).thenReturn(activeUsd);
        assertThrows(BusinessException.class, () -> accountService.updateAccountBalance("A1", new BigDecimal("-150.00")));
    }

    @Test
    void validateAccountsForPayment_sameAccount_throws() {
        assertThrows(BusinessException.class, () -> accountService.validateAccountsForPayment("A", "A", "USD"));
    }
}


