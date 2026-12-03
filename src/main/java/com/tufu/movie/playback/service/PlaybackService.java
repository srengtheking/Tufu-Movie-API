package com.tufu.movie.playback.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.viewer.service.ViewerStateService;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.episode.mapper.EpisodeMapper;
import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.playback.dto.PlaybackResponse;
import com.tufu.movie.storage.MediaUrls;
import com.tufu.movie.storage.hls.HlsLadder;
import com.tufu.movie.storage.hls.HlsStatus;
import com.tufu.movie.storage.hls.VideoRendition;
import com.tufu.movie.storage.hls.VideoRenditionRepository;
import com.tufu.movie.storage.service.StorageService;
import com.tufu.movie.watchhistory.entity.WatchHistory;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

/**
 * Hands out a stream URL only after checking, on the server, that the content
 * is
 * published and that the client may watch it (free or bought).
 */
@Service
public class PlaybackService {

    private final MovieRepository movieRepository;
    private final EpisodeRepository episodeRepository;
    private final WatchHistoryRepository watchHistoryRepository;
    private final ViewerStateService viewerStateService;
    private final StorageService storageService;
    private final VideoRenditionRepository renditionRepository;

    public PlaybackService(
            MovieRepository movieRepository,
            EpisodeRepository episodeRepository,
            WatchHistoryRepository watchHistoryRepository,
            ViewerStateService viewerStateService,
            StorageService storageService,
            VideoRenditionRepository renditionRepository) {
        this.movieRepository = movieRepository;
        this.episodeRepository = episodeRepository;
        this.watchHistoryRepository = watchHistoryRepository;
        this.viewerStateService = viewerStateService;
        this.storageService = storageService;
        this.renditionRepository = renditionRepository;
    }

    @Transactional(readOnly = true)
    public PlaybackResponse movie(Long clientId, Long movieId) {
        Movie movie = movieRepository.findByIdAndStatus(movieId, ContentStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Movie"));
        if (!viewerStateService.canWatch(clientId, movie)) {
            throw purchaseRequired("MOVIE", movie.getId(), movie.getPrice());
        }
        int position = watchHistoryRepository.findByClient_IdAndMovie_Id(clientId, movieId)
                .map(PlaybackService::resumeAt).orElse(0);
        Source source = source(movie.getVideoAssetKey(), movie.getVideoUrl());
        return new PlaybackResponse("MOVIE", movie.getId(), movie.getTitle(), null,
                MediaUrls.toAbsolute(movie.getBackdropUrl() != null ? movie.getBackdropUrl() : movie.getPosterUrl()),
                source.url(), source.expiresAt(), source.qualities(), position, movie.getDurationMinutes(), null, null);
    }

    @Transactional(readOnly = true)
    public PlaybackResponse episode(Long clientId, Long episodeId) {
        Episode episode = episodeRepository.findWithSeriesById(episodeId)
                .filter(e -> e.isPublished() && e.getSeason().getSeries().isPublished())
                .orElseThrow(() -> new ResourceNotFoundException("Episode"));
        Series series = episode.getSeason().getSeries();
        if (!viewerStateService.canWatch(clientId, series)) {
            throw purchaseRequired("SERIES", series.getId(), series.getPrice());
        }
        int position = watchHistoryRepository.findByClient_IdAndEpisode_Id(clientId, episodeId)
                .map(PlaybackService::resumeAt).orElse(0);

        List<Episode> ordered = episodeRepository.findInOrder(series.getId(), ContentStatus.PUBLISHED);
        Episode next = null;
        for (int i = 0; i < ordered.size() - 1; i++) {
            if (ordered.get(i).getId().equals(episodeId)) {
                next = ordered.get(i + 1);
                break;
            }
        }

        Source source = source(episode.getVideoAssetKey(), episode.getVideoUrl());
        String subtitle = "S" + episode.getSeason().getSeasonNumber() + " · E" + episode.getEpisodeNumber()
                + " · " + episode.getTitle();
        return new PlaybackResponse("EPISODE", episode.getId(), series.getTitle(), subtitle,
                MediaUrls.toAbsolute(episode.getThumbnailUrl() != null ? episode.getThumbnailUrl()
                        : series.getBackdropUrl() != null ? series.getBackdropUrl() : series.getPosterUrl()),
                source.url(), source.expiresAt(), source.qualities(), position, episode.getDurationMinutes(),
                series.getId(),
                next == null ? null : EpisodeMapper.toResponse(next, null));
    }

    /**
     * Uploaded video: its HLS master playlist when the ladder is ready, else the
     * original
     * file. Both are signed and expire together. External URL: passed through
     * as-is.
     */
    Source source(String assetKey, String externalUrl) {
        if (assetKey != null && !assetKey.isBlank()) {
            Instant expiresAt = storageService.playbackExpiry();
            List<Integer> heights = readyHeights(assetKey);
            if (!heights.isEmpty()) {
                List<PlaybackResponse.Quality> qualities = heights.stream()
                        .sorted(Comparator.reverseOrder())
                        .map(h -> new PlaybackResponse.Quality(h + "p", h,
                                storageService.signedHlsUrl(assetKey, h + "p.m3u8", expiresAt)))
                        .toList();
                return new Source(storageService.signedHlsUrl(assetKey, HlsLadder.MASTER, expiresAt),
                        expiresAt, qualities);
            }
            return new Source(storageService.signedUrl(assetKey, expiresAt), expiresAt, null);
        }
        if (externalUrl != null && !externalUrl.isBlank()) {
            return new Source(externalUrl, null, null);
        }
        throw new ResourceNotFoundException("Video");
    }

    /**
     * Rendition heights when the HLS output is READY and still on disk; empty
     * otherwise.
     */
    private List<Integer> readyHeights(String assetKey) {
        return renditionRepository.findById(assetKey)
                .filter(r -> r.getStatus() == HlsStatus.READY)
                .map(VideoRendition::heightList)
                .filter(h -> !h.isEmpty() && storageService.hlsReady(assetKey))
                .orElse(List.of());
    }

    private static int resumeAt(WatchHistory history) {
        return history.isCompleted() ? 0 : history.getProgressSeconds();
    }

    private static ErrorResponseException purchaseRequired(String type, Long id, int price) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED,
                "SERIES".equals(type) ? "Buy this series to watch it" : "Buy this movie to watch it");
        detail.setProperty("code", "PURCHASE_REQUIRED");
        detail.setProperty("contentType", type);
        detail.setProperty("contentId", id);
        detail.setProperty("price", price);
        return new ErrorResponseException(HttpStatus.PAYMENT_REQUIRED, detail, null);
    }

    record Source(String url, Instant expiresAt, List<PlaybackResponse.Quality> qualities) {
    }
}
