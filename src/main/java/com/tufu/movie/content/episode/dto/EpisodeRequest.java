package com.tufu.movie.content.episode.dto;

import com.tufu.movie.common.ContentStatus;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * {@code episodeNumber} defaults to the next number in the season;
 * {@code status} to DRAFT.
 */
public record EpisodeRequest(
        
                @Min(value = 1, message = "Episode number must be at least 1") 
                @Max(10000) 
                Integer episodeNumber,

                @NotBlank(message = "Title is required") 
                @Size(max = 200, message = "Title is too long")
                String title,

                @Size(max = 5000, message = "Description is too long") 
                String description,

                @Min(value = 1, message = "Duration must be at least 1 minute") 
                @Max(1000) 
                Integer durationMinutes,

                @Size(max = 1024) 
                String thumbnailUrl,

                @Size(max = 120) 
                String videoAssetKey,

                @Size(max = 1024) 
                String videoUrl,
                ContentStatus status) {
}
