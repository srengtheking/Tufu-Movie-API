package com.tufu.movie.content.season.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.content.episode.dto.EpisodeResponse;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SeasonResponse(
        Long id,
        Long seriesId,
        int seasonNumber,
        String title,
        String description,
        int episodeCount,
        List<EpisodeResponse> episodes) {
}
