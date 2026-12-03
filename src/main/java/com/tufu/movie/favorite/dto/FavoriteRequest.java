package com.tufu.movie.favorite.dto;

/** Exactly one of {@code movieId} or {@code seriesId}. */
public record FavoriteRequest(Long movieId, Long seriesId) {
}
