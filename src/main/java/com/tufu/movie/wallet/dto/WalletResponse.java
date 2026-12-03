package com.tufu.movie.wallet.dto;

import java.util.List;

/** Current balance plus the 20 most recent transactions. */
public record WalletResponse(long balance, List<WalletTransactionResponse> recentTransactions) {
}
