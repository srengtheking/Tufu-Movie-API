package com.tufu.movie.content.episode.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.common.ContentStatus;

/** Video source fields and status are only filled in for admin responses. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EpisodeResponse(
        Long id,
        Long seasonId,
        Long seriesId,
        int seasonNumber,
        int episodeNumber,
        String title,
        String description,
        Integer durationMinutes,
        String thumbnailUrl,
        ContentStatus status,
        boolean hasVideo,
        String videoAssetKey,
        String videoUrl,
        String videoProcessing,
        Integer progressSeconds,
        Instant createdAt,
        Instant updatedAt) {
}
