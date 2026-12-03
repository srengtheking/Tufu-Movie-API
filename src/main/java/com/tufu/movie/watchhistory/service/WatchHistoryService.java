package com.tufu.movie.watchhistory.service;

import java.time.Instant;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.client.repository.ClientRepository;
import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.common.Pages;
import com.tufu.movie.common.ViewerState;
import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.episode.mapper.EpisodeMapper;
import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.movie.mapper.MovieMapper;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.storage.MediaUrls;
import com.tufu.movie.watchhistory.dto.ProgressRequest;
import com.tufu.movie.watchhistory.dto.WatchHistoryResponse;
import com.tufu.movie.watchhistory.entity.WatchHistory;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

@Service
public class WatchHistoryService {

    /**
     * Past this share of the runtime, a title counts as watched and restarts from
     * the top.
     */
    private static final double COMPLETED_RATIO = 0.95;

    private final WatchHistoryRepository historyRepository;
    private final ClientRepository clientRepository;
    private final MovieRepository movieRepository;
    private final EpisodeRepository episodeRepository;

    public WatchHistoryService(
            WatchHistoryRepository historyRepository,
            ClientRepository clientRepository,
            MovieRepository movieRepository,
            EpisodeRepository episodeRepository) {
        this.historyRepository = historyRepository;
        this.clientRepository = clientRepository;
        this.movieRepository = movieRepository;
        this.episodeRepository = episodeRepository;
    }

    /** Most recently watched first. */
    @Transactional(readOnly = true)
    public PageResponse<WatchHistoryResponse> list(Long clientId, int page, int size) {
        return PageResponse.of(
                historyRepository.findByClient_Id(clientId,
                        Pages.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"))),
                WatchHistoryService::toResponse);
    }

    @Transactional
    public WatchHistoryResponse saveProgress(Long clientId, ProgressRequest request) {
        if ((request.movieId() == null) == (request.episodeId() == null)) {
            throw new BadRequestException("Send a movieId or an episodeId");
        }
        WatchHistory entry;
        if (request.movieId() != null) {
            Movie movie = movieRepository.findByIdAndStatus(request.movieId(), ContentStatus.PUBLISHED)
                    .orElseThrow(() -> new ResourceNotFoundException("Movie"));
            entry = historyRepository.findByClient_IdAndMovie_Id(clientId, movie.getId()).orElseGet(() -> {
                WatchHistory h = new WatchHistory();
                h.setClient(clientRepository.getReferenceById(clientId));
                h.setMovie(movie);
                return h;
            });
        } else {
            Episode episode = episodeRepository.findWithSeriesById(request.episodeId())
                    .filter(e -> e.isPublished() && e.getSeason().getSeries().isPublished())
                    .orElseThrow(() -> new ResourceNotFoundException("Episode"));
            entry = historyRepository.findByClient_IdAndEpisode_Id(clientId, episode.getId()).orElseGet(() -> {
                WatchHistory h = new WatchHistory();
                h.setClient(clientRepository.getReferenceById(clientId));
                h.setEpisode(episode);
                return h;
            });
        }

        int position = request.positionSeconds();
        Integer duration = request.durationSeconds() != null ? request.durationSeconds() : entry.getDurationSeconds();
        if (duration != null && position > duration) {
            position = duration;
        }
        entry.setProgressSeconds(position);
        entry.setDurationSeconds(duration);
        entry.setCompleted(duration != null && position >= duration * COMPLETED_RATIO);
        entry.setUpdatedAt(Instant.now());
        return toResponse(historyRepository.save(entry));
    }

    @Transactional
    public void remove(Long clientId, Long id) {
        WatchHistory entry = historyRepository.findByIdAndClient_Id(id, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("History entry"));
        historyRepository.delete(entry);
    }

    private static WatchHistoryResponse toResponse(WatchHistory h) {
        if (h.getMovie() != null) {
            return new WatchHistoryResponse(h.getId(), "MOVIE",
                    MovieMapper.toResponse(h.getMovie(), new ViewerState(true, null, h.getProgressSeconds())),
                    null, null, null, null, h.getProgressSeconds(), h.getDurationSeconds(), h.isCompleted(),
                    h.getUpdatedAt());
        }
        Series series = h.getEpisode().getSeason().getSeries();
        return new WatchHistoryResponse(h.getId(), "EPISODE", null,
                EpisodeMapper.toResponse(h.getEpisode(), h.getProgressSeconds()),
                series.getId(), series.getTitle(), MediaUrls.toAbsolute(series.getPosterUrl()),
                h.getProgressSeconds(), h.getDurationSeconds(), h.isCompleted(), h.getUpdatedAt());
    }
}
