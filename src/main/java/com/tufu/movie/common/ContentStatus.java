package com.tufu.movie.common;

/** Lifecycle of a movie, series or episode. Only PUBLISHED content is visible to clients. */
public enum ContentStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED
}
