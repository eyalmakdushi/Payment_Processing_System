package com.example.payment.controller;

import com.example.payment.model.PaymentRequest;
import com.example.payment.model.PaymentResponse;
import com.example.payment.service.PaymentService;
import com.example.payment.model.PaymentStatisticsResponse;
import org.springframework.data.domain.Page;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for payment-related operations.
 * 
 * This controller provides HTTP endpoints for payment processing, retrieval,
 * cancellation, and statistics. It handles all payment-related API requests
 * and delegates business logic to the PaymentService.
 * 
 * All endpoints are prefixed with "/payments" and return JSON responses.
 * The controller uses Spring's validation framework to ensure request data integrity.
 * 
 * Supported operations:
 * - POST /payments - Create a new payment
 * - GET /payments/{id} - Get payment by ID
 * - GET /payments/account/{accountId} - Get payments for an account
 * - GET /payments/account/{accountId}/statistics - Get payment statistics
 * - POST /payments/{id}/cancel - Cancel a payment
 * 
 * @author Payment Processing Team
 * @version 1.0.0
 * @since 1.0.0
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Creates a new payment transaction.
     * 
     * @param request payment request with source, destination, amount, and currency
     * @return payment response with transaction details
     */
    @PostMapping
    public ResponseEntity<PaymentResponse> create(@Valid @RequestBody PaymentRequest request) {
        PaymentResponse res = paymentService.createPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable String paymentId) {
        PaymentResponse resp = paymentService.getPaymentById(paymentId);
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/account/{accountId}/statistics")
    public ResponseEntity<PaymentStatisticsResponse> getStatistics(
            @PathVariable String accountId,
            @RequestParam(name = "period") String period,
            @RequestParam(name = "date", required = false) String dateIso // אופציונלי
    ) {
        PaymentStatisticsResponse resp = paymentService.getStatistics(accountId, period, dateIso);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/{paymentId}/cancel")
    public ResponseEntity<PaymentResponse> cancel(@PathVariable String paymentId) {
        PaymentResponse resp = paymentService.cancelPayment(paymentId);
        return ResponseEntity.ok(resp); // אפשר גם 202/200, במטלה ביקשו POST cancel
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<Page<PaymentResponse>> listForAccount(
            @PathVariable String accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        return ResponseEntity.ok(paymentService.listForAccount(accountId, page, size, status, startDate, endDate));
    }




}
