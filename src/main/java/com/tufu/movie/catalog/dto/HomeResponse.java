package com.tufu.movie.catalog.dto;

import java.util.List;

import com.tufu.movie.content.genre.dto.GenreResponse;
import com.tufu.movie.content.movie.dto.MovieResponse;
import com.tufu.movie.content.series.dto.SeriesResponse;

/** Everything the home screen needs in one call. {@code featured} is null when nothing is published. */
public record HomeResponse(
        MovieResponse featured,
        List<MovieResponse> trending,
        List<MovieResponse> newReleases,
        List<SeriesResponse> series,
        List<GenreResponse> genres) {
}
