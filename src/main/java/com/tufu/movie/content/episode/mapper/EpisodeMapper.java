package com.tufu.movie.content.episode.mapper;

import com.tufu.movie.content.episode.dto.EpisodeResponse;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.storage.MediaUrls;

public final class EpisodeMapper {

    private EpisodeMapper() {
    }

    public static EpisodeResponse toResponse(Episode episode, Integer progressSeconds) {
        return map(episode, false, progressSeconds);
    }

    public static EpisodeResponse toAdminResponse(Episode episode) {
        return map(episode, true, null);
    }

    private static EpisodeResponse map(Episode episode, boolean admin, Integer progressSeconds) {
        return new EpisodeResponse(
                episode.getId(),
                episode.getSeason().getId(),
                episode.getSeason().getSeries().getId(),
                episode.getSeason().getSeasonNumber(),
                episode.getEpisodeNumber(),
                episode.getTitle(),
                episode.getDescription(),
                episode.getDurationMinutes(),
                MediaUrls.toAbsolute(episode.getThumbnailUrl()),
                admin ? episode.getStatus() : null,
                episode.hasVideo(),
                admin ? episode.getVideoAssetKey() : null,
                admin ? episode.getVideoUrl() : null,
                admin ? episode.getVideoProcessing() : null,
                progressSeconds,
                admin ? episode.getCreatedAt() : null,
                admin ? episode.getUpdatedAt() : null);
    }
}
