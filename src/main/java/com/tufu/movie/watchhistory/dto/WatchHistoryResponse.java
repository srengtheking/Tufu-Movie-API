package com.tufu.movie.watchhistory.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.content.episode.dto.EpisodeResponse;
import com.tufu.movie.content.movie.dto.MovieResponse;

/**
 * For episodes, {@code seriesId}/{@code seriesTitle}/{@code seriesPosterUrl} describe the series
 * the episode belongs to.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WatchHistoryResponse(
        Long id,
        String contentType,
        MovieResponse movie,
        EpisodeResponse episode,
        Long seriesId,
        String seriesTitle,
        String seriesPosterUrl,
        int progressSeconds,
        Integer durationSeconds,
        boolean completed,
        Instant updatedAt) {
}
