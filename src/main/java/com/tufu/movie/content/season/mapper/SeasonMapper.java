package com.tufu.movie.content.season.mapper;

import java.util.List;
import java.util.Map;

import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.episode.mapper.EpisodeMapper;
import com.tufu.movie.content.season.dto.SeasonResponse;
import com.tufu.movie.content.season.entity.Season;

public final class SeasonMapper {

    private SeasonMapper() {
    }

    /** Public view: published episodes only, with resume positions. */
    public static SeasonResponse toResponse(Season season, boolean withEpisodes, Map<Long, Integer> progress) {
        List<Episode> published = season.getEpisodes().stream().filter(Episode::isPublished).toList();
        return new SeasonResponse(
                season.getId(),
                season.getSeries().getId(),
                season.getSeasonNumber(),
                season.getTitle(),
                season.getDescription(),
                published.size(),
                withEpisodes
                        ? published.stream().map(e -> EpisodeMapper.toResponse(e, progress.get(e.getId()))).toList()
                        : null);
    }

    /** Admin view: every episode. */
    public static SeasonResponse toAdminResponse(Season season, boolean withEpisodes) {
        return new SeasonResponse(
                season.getId(),
                season.getSeries().getId(),
                season.getSeasonNumber(),
                season.getTitle(),
                season.getDescription(),
                season.getEpisodes().size(),
                withEpisodes ? season.getEpisodes().stream().map(EpisodeMapper::toAdminResponse).toList() : null);
    }
}
