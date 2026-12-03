package com.tufu.movie.content.season.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** {@code seasonNumber} defaults to the next number in the series. */
public record SeasonRequest(
        @Min(value = 1, message = "Season number must be at least 1") @Max(1000) Integer seasonNumber,
        @Size(max = 200, message = "Title is too long") String title,
        @Size(max = 5000, message = "Description is too long") String description) {
}
