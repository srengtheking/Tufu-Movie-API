package com.tufu.movie.content.series.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.ViewerState;
import com.tufu.movie.content.genre.dto.GenreResponse;
import com.tufu.movie.content.season.dto.SeasonResponse;

/** {@code seasons} is only filled in on the detail endpoint. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SeriesResponse(
        Long id,
        String type,
        String title,
        String description,
        Integer releaseYear,
        String ageRating,
        Double rating,
        String posterUrl,
        String backdropUrl,
        String trailerUrl,
        int price,
        boolean free,
        boolean featured,
        ContentStatus status,
        List<GenreResponse> genres,
        Integer seasonCount,
        Integer episodeCount,
        List<SeasonResponse> seasons,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt,
        ViewerState viewer) {
}
