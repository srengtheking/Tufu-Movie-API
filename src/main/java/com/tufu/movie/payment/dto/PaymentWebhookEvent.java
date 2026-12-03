package com.tufu.movie.payment.dto;

/**
 * Body the payment provider (or a gateway adapter in front of it) POSTs to
 * {@code /payments/webhook}, signed with
 * {@code X-Tufu-Signature: sha256=<hex HMAC of the raw body>}.
 *
 * @param status PAID or FAILED
 */
public record PaymentWebhookEvent(
                String reference,
                String status,
                String transactionId,
                Long amountCents,
                String currency,
                String failureReason) {
}
