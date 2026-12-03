package com.tufu.movie.users.dto;

/** Fields left null are not changed. */
public record UserStatusRequest(Boolean enable, Boolean locked) {
}
