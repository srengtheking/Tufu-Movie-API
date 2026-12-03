package com.tufu.movie.content.movie.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.ViewerState;
import com.tufu.movie.content.genre.dto.GenreResponse;

/**
 * Video source fields ({@code videoAssetKey}, {@code videoUrl}) are only filled in for admin
 * responses; clients get a playback URL from {@code /playback} after the access check.
 * {@code viewer} is only present for a signed-in client.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MovieResponse(
        Long id,
        String type,
        String title,
        String description,
        Integer releaseYear,
        Integer durationMinutes,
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
        boolean hasVideo,
        String videoAssetKey,
        String videoUrl,
        String videoProcessing,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt,
        ViewerState viewer) {
}
