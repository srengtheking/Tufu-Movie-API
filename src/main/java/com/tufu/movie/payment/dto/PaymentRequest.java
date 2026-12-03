package com.tufu.movie.payment.dto;

import com.tufu.movie.payment.entity.Payment;

import jakarta.validation.constraints.NotNull;

public record PaymentRequest(
                @NotNull(message = "Choose a coin package") Long packageId,
                @NotNull(message = "Choose a payment method") Payment.Method method) {
}
