package com.tufu.movie.wallet.dto;

import java.time.Instant;

import com.tufu.movie.wallet.entity.WalletTransaction;

public record WalletTransactionResponse(
        Long id,
        WalletTransaction.Type type,
        long amount,
        long balanceAfter,
        String description,
        Instant createdAt) {

    public static WalletTransactionResponse of(WalletTransaction tx) {
        return new WalletTransactionResponse(tx.getId(), tx.getType(), tx.getAmount(), tx.getBalanceAfter(),
                tx.getDescription(), tx.getCreatedAt());
    }
}
