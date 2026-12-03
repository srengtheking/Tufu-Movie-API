package com.tufu.movie.watchhistory.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Exactly one of {@code movieId} or {@code episodeId}. Players send this every ~15 s and on pause/exit. */
public record ProgressRequest(
        Long movieId,
        Long episodeId,
        @NotNull(message = "positionSeconds is required") @Min(0) @Max(86_400) Integer positionSeconds,
        @Min(1) @Max(86_400) Integer durationSeconds) {
}
