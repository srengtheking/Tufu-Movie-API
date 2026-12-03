package com.tufu.movie.payment.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.payment.entity.Payment;

/**
 * @param sandbox  true when this server lets the app complete the payment
 *                 without a real
 *                 provider ({@code POST /payments/{id}/sandbox/complete})
 * @param balance  wallet balance after the payment completed (only on
 *                 completion responses)
 * @param clientId client fields are only filled in for admin responses
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentResponse(
        Long id,
        String reference,
        Payment.Status status,
        Payment.Method method,
        Long packageId,
        String packageName,
        int coins,
        long amountCents,
        String currency,
        String failureReason,
        boolean sandbox,
        Long balance,
        Instant createdAt,
        Instant paidAt,
        Long clientId,
        String clientName,
        String clientEmail) {

    public static PaymentResponse of(Payment p, boolean sandbox, Long balance) {
        return new PaymentResponse(p.getId(), p.getReference(), p.getStatus(), p.getMethod(),
                p.getCoinPackage().getId(), p.getCoinPackage().getName(), p.getCoins(), p.getAmountCents(),
                p.getCurrency(), p.getFailureReason(), sandbox, balance, p.getCreatedAt(), p.getPaidAt(),
                null, null, null);
    }

    public static PaymentResponse forAdmin(Payment p) {
        return new PaymentResponse(p.getId(), p.getReference(), p.getStatus(), p.getMethod(),
                p.getCoinPackage().getId(), p.getCoinPackage().getName(), p.getCoins(), p.getAmountCents(),
                p.getCurrency(), p.getFailureReason(), false, null, p.getCreatedAt(), p.getPaidAt(),
                p.getClient().getId(), p.getClient().getUsername(), p.getClient().getEmail());
    }
}
