package com.tufu.movie.wallet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Manual coin correction by staff. Negative amounts remove coins. */
public record WalletAdjustmentRequest(
        @NotNull(message = "Amount is required") Long amount,
        @NotBlank(message = "Reason is required") @Size(max = 200) String reason) {
}
