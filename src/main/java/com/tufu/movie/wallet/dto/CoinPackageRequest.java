package com.tufu.movie.wallet.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CoinPackageRequest(
        @NotBlank(message = "Name is required") @Size(max = 80) String name,
        @NotNull(message = "Coins is required") @Min(value = 1, message = "Coins must be at least 1") @Max(10_000_000) Integer coins,
        @Min(value = 0, message = "Bonus cannot be negative") @Max(10_000_000) Integer bonusCoins,
        @NotNull(message = "Price is required") @Min(value = 1, message = "Price must be at least 1 cent") Long priceCents,
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter code") String currency,
        Boolean active,
        Integer sortOrder) {
}
