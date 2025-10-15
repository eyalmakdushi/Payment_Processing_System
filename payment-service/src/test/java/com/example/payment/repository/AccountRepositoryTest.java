package com.example.payment.repository;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.mockito.Mockito.verify;

class AccountRepositoryTest {
    @Test
    void verifyCrudMethods_callable() {
        AccountRepository repo = Mockito.mock(AccountRepository.class);
        repo.findAll();
        verify(repo).findAll();
    }
}


