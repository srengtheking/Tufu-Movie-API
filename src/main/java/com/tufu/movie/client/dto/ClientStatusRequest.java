package com.tufu.movie.client.dto;

import jakarta.validation.constraints.NotNull;

public record ClientStatusRequest(@NotNull(message = "active is required") Boolean active) {
}
