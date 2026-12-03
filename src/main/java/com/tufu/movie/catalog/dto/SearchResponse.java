package com.tufu.movie.catalog.dto;

import java.util.List;

import com.tufu.movie.content.movie.dto.MovieResponse;
import com.tufu.movie.content.series.dto.SeriesResponse;

public record SearchResponse(List<MovieResponse> movies, List<SeriesResponse> series, long totalMovies, long totalSeries) {
}
