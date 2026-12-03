package com.tufu.movie.favorite.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.content.movie.dto.MovieResponse;
import com.tufu.movie.content.series.dto.SeriesResponse;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FavoriteResponse(
        Long id,
        String contentType,
        MovieResponse movie,
        SeriesResponse series,
        Instant createdAt) {
}
