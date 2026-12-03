package com.tufu.movie.content.movie.dto;

import java.util.List;

import com.tufu.movie.common.ContentStatus;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Create/replace a movie. {@code status} defaults to DRAFT. */
public record MovieRequest(
        @NotBlank(message = "Title is required") @Size(max = 200, message = "Title is too long") String title,
        @Size(max = 5000, message = "Description is too long") String description,
        @Min(value = 1888, message = "Enter a valid year") @Max(value = 2100, message = "Enter a valid year") Integer releaseYear,
        @Min(value = 1, message = "Duration must be at least 1 minute") @Max(value = 1000) Integer durationMinutes,
        @Size(max = 10) String ageRating,
        @DecimalMin(value = "0.0", message = "Rating must be 0 to 10") @DecimalMax(value = "10.0", message = "Rating must be 0 to 10") Double rating,
        @Size(max = 1024) String posterUrl,
        @Size(max = 1024) String backdropUrl,
        @Size(max = 1024) String trailerUrl,
        @Size(max = 120) String videoAssetKey,
        @Size(max = 1024) String videoUrl,
        @Min(value = 0, message = "Price cannot be negative") @Max(value = 1_000_000) Integer price,
        Boolean featured,
        ContentStatus status,
        List<Long> genreIds) {
}
