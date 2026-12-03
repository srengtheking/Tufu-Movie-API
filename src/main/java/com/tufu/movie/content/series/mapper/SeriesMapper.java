package com.tufu.movie.content.series.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.tufu.movie.common.ViewerState;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.genre.dto.GenreResponse;
import com.tufu.movie.content.genre.entity.Genre;
import com.tufu.movie.content.season.dto.SeasonResponse;
import com.tufu.movie.content.season.mapper.SeasonMapper;
import com.tufu.movie.content.series.dto.SeriesResponse;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.storage.MediaUrls;

public final class SeriesMapper {

    private SeriesMapper() {
    }

    /** List item for the public catalog. */
    public static SeriesResponse toResponse(Series series, ViewerState viewer) {
        return map(series, false, null, viewer);
    }

    /** Detail with seasons and their published episodes. */
    public static SeriesResponse toDetailResponse(Series series, ViewerState viewer, Map<Long, Integer> progress) {
        List<SeasonResponse> seasons = series.getSeasons().stream()
                .map(s -> SeasonMapper.toResponse(s, true, progress))
                .filter(s -> s.episodeCount() > 0)
                .toList();
        return map(series, false, seasons, viewer);
    }

    public static SeriesResponse toAdminResponse(Series series, boolean withSeasons) {
        List<SeasonResponse> seasons = withSeasons
                ? series.getSeasons().stream().map(s -> SeasonMapper.toAdminResponse(s, true)).toList()
                : null;
        return map(series, true, seasons, null);
    }

    private static SeriesResponse map(Series series, boolean admin, List<SeasonResponse> seasons, ViewerState viewer) {
        List<GenreResponse> genres = series.getGenres().stream()
                .sorted(Comparator.comparing(Genre::getName))
                .map(GenreResponse::of)
                .toList();
        int episodeCount = (int) series.getSeasons().stream()
                .flatMap(s -> s.getEpisodes().stream())
                .filter(e -> admin || e.isPublished())
                .count();
        int seasonCount = (int) series.getSeasons().stream()
                .filter(s -> admin || s.getEpisodes().stream().anyMatch(Episode::isPublished))
                .count();
        return new SeriesResponse(
                series.getId(),
                "SERIES",
                series.getTitle(),
                series.getDescription(),
                series.getReleaseYear(),
                series.getAgeRating(),
                series.getRating(),
                MediaUrls.toAbsolute(series.getPosterUrl()),
                MediaUrls.toAbsolute(series.getBackdropUrl()),
                series.getTrailerUrl(),
                series.getPrice(),
                series.isFree(),
                series.isFeatured(),
                admin ? series.getStatus() : null,
                genres,
                seasonCount,
                episodeCount,
                seasons,
                series.getPublishedAt(),
                admin ? series.getCreatedAt() : null,
                admin ? series.getUpdatedAt() : null,
                viewer);
    }
}
