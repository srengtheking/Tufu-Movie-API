package com.tufu.movie.content.genre.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GenreRequest(
        @NotBlank(message = "Genre name is required") @Size(max = 60, message = "Genre name is too long") String name) {
}
