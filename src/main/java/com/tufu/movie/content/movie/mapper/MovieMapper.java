package com.tufu.movie.content.movie.mapper;

import java.util.Comparator;
import java.util.List;

import com.tufu.movie.common.ViewerState;
import com.tufu.movie.content.genre.dto.GenreResponse;
import com.tufu.movie.content.movie.dto.MovieResponse;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.storage.MediaUrls;

public final class MovieMapper {

    private MovieMapper() {
    }

    /** Public view: no video source. */
    public static MovieResponse toResponse(Movie movie, ViewerState viewer) {
        return map(movie, false, viewer);
    }

    /** Admin view: includes the video source. */
    public static MovieResponse toAdminResponse(Movie movie) {
        return map(movie, true, null);
    }

    private static MovieResponse map(Movie movie, boolean admin, ViewerState viewer) {
        List<GenreResponse> genres = movie.getGenres().stream()
                .sorted(Comparator.comparing(g -> g.getName()))
                .map(GenreResponse::of)
                .toList();
        return new MovieResponse(
                movie.getId(),
                "MOVIE",
                movie.getTitle(),
                movie.getDescription(),
                movie.getReleaseYear(),
                movie.getDurationMinutes(),
                movie.getAgeRating(),
                movie.getRating(),
                MediaUrls.toAbsolute(movie.getPosterUrl()),
                MediaUrls.toAbsolute(movie.getBackdropUrl()),
                movie.getTrailerUrl(),
                movie.getPrice(),
                movie.isFree(),
                movie.isFeatured(),
                admin ? movie.getStatus() : null,
                genres,
                movie.hasVideo(),
                admin ? movie.getVideoAssetKey() : null,
                admin ? movie.getVideoUrl() : null,
                admin ? movie.getVideoProcessing() : null,
                movie.getPublishedAt(),
                admin ? movie.getCreatedAt() : null,
                admin ? movie.getUpdatedAt() : null,
                viewer);
    }
}
