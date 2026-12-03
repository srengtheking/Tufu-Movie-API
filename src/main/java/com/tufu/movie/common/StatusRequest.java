package com.tufu.movie.common;

import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull(message = "Status is required") ContentStatus status) {
}
