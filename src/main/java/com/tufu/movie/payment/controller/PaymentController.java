package com.tufu.movie.payment.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.common.PageResponse;
import com.tufu.movie.payment.dto.PaymentRequest;
import com.tufu.movie.payment.dto.PaymentResponse;
import com.tufu.movie.payment.entity.Payment;
import com.tufu.movie.payment.service.PaymentService;
import com.tufu.movie.security.Principals;

import jakarta.validation.Valid;

@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** Starts checkout for a coin pack. */
    @PostMapping("/payments")
    public ResponseEntity<PaymentResponse> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.create(Principals.clientId(jwt), request));
    }

    @GetMapping("/payments")
    public ResponseEntity<PageResponse<PaymentResponse>> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(paymentService.list(Principals.clientId(jwt), page, size));
    }

    @GetMapping("/payments/{id}")
    public ResponseEntity<PaymentResponse> get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(paymentService.get(Principals.clientId(jwt), id));
    }

    @PostMapping("/payments/{id}/cancel")
    public ResponseEntity<PaymentResponse> cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(paymentService.cancel(Principals.clientId(jwt), id));
    }

    /**
     * Development only (404 when the sandbox is off). {@code success=false}
     * simulates a decline.
     */
    @PostMapping("/payments/{id}/sandbox/complete")
    public ResponseEntity<PaymentResponse> sandboxComplete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean success) {
        return ResponseEntity.ok(paymentService.sandboxComplete(Principals.clientId(jwt), id, success));
    }

    /**
     * Payment provider callback. Authenticated by HMAC signature, not by a user
     * token.
     */
    @PostMapping("/payments/webhook")
    public ResponseEntity<Void> webhook(@RequestBody byte[] body,
            @RequestHeader(name = "X-Tufu-Signature", required = false) String signature) {
        paymentService.handleWebhook(body, signature);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/payments")
    @PreAuthorize("hasAuthority('PAYMENT_MANAGE')")
    public ResponseEntity<PageResponse<PaymentResponse>> adminSearch(
            @RequestParam(required = false) Payment.Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(paymentService.adminSearch(status, page, size));
    }
}
