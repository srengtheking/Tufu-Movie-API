package com.tufu.movie.wallet.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.content.movie.dto.MovieResponse;
import com.tufu.movie.content.series.dto.SeriesResponse;

/** @param balance the wallet balance after this purchase (only on the purchase response) */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PurchaseResponse(
        Long id,
        String contentType,
        MovieResponse movie,
        SeriesResponse series,
        int price,
        Long balance,
        Instant createdAt) {
}
