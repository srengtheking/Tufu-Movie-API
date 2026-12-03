package com.tufu.movie.wallet.dto;

/** Exactly one of {@code movieId} or {@code seriesId}. */
public record PurchaseRequest(Long movieId, Long seriesId) {
}
