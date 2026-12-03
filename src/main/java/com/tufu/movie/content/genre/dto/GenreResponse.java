package com.tufu.movie.content.genre.dto;

import com.tufu.movie.content.genre.entity.Genre;

public record GenreResponse(Long id, String name, String slug) {

    public static GenreResponse of(Genre genre) {
        return new GenreResponse(genre.getId(), genre.getName(), genre.getSlug());
    }
}
