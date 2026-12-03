package com.tufu.movie.content;

import org.springframework.data.domain.Sort;

/** Sort options shared by the public movie and series catalogs. */
public final class ContentSort {

    private ContentSort() {
    }

    public static Sort forBrowse(String sort) {
        return switch (sort == null ? "" : sort) {
            case "rating" -> Sort.by(Sort.Order.desc("rating").nullsLast(), Sort.Order.desc("publishedAt"));
            case "title" -> Sort.by("title");
            case "year" -> Sort.by(Sort.Order.desc("releaseYear").nullsLast(), Sort.Order.asc("title"));
            default -> Sort.by(Sort.Direction.DESC, "publishedAt");
        };
    }
}
