package com.example.payment.controller;

import com.example.payment.model.Account;
import com.example.payment.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<Account> create(@Valid @RequestBody Account account) {
        Account saved = accountService.saveAndRefreshCache(account);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/{id}")
    public Account getById(@PathVariable String id) {
        return accountService.getAccount(id);
    }

    @GetMapping
    public List<Account> findAll() {
        return accountService.findAll();
    }
}
