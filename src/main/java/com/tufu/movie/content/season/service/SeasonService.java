package com.tufu.movie.content.season.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.exception.ConflictException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.viewer.service.ViewerStateService;
import com.tufu.movie.content.episode.dto.EpisodeResponse;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.episode.mapper.EpisodeMapper;
import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.season.dto.SeasonRequest;
import com.tufu.movie.content.season.dto.SeasonResponse;
import com.tufu.movie.content.season.entity.Season;
import com.tufu.movie.content.season.mapper.SeasonMapper;
import com.tufu.movie.content.season.repository.SeasonRepository;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.content.series.repository.SeriesRepository;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

@Service
public class SeasonService {

    private final SeasonRepository seasonRepository;
    private final SeriesRepository seriesRepository;
    private final EpisodeRepository episodeRepository;
    private final WatchHistoryRepository watchHistoryRepository;
    private final ViewerStateService viewerStateService;

    public SeasonService(
            SeasonRepository seasonRepository,
            SeriesRepository seriesRepository,
            EpisodeRepository episodeRepository,
            WatchHistoryRepository watchHistoryRepository,
            ViewerStateService viewerStateService) {
        this.seasonRepository = seasonRepository;
        this.seriesRepository = seriesRepository;
        this.episodeRepository = episodeRepository;
        this.watchHistoryRepository = watchHistoryRepository;
        this.viewerStateService = viewerStateService;
    }

    /** Published episodes of a season in a published series. */
    @Transactional(readOnly = true)
    public List<EpisodeResponse> publishedEpisodes(Long seasonId, Long clientId) {
        Season season = get(seasonId);
        if (!season.getSeries().isPublished()) {
            throw new ResourceNotFoundException("Season");
        }
        List<Episode> episodes = episodeRepository.findBySeason_IdAndStatusOrderByEpisodeNumberAsc(seasonId,
                ContentStatus.PUBLISHED);
        Map<Long, Integer> progress = viewerStateService.episodeProgress(clientId,
                episodes.stream().map(Episode::getId).toList());
        return episodes.stream().map(e -> EpisodeMapper.toResponse(e, progress.get(e.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public List<SeasonResponse> adminList(Long seriesId) {
        if (!seriesRepository.existsById(seriesId)) {
            throw new ResourceNotFoundException("Series");
        }
        return seasonRepository.findBySeries_IdOrderBySeasonNumberAsc(seriesId).stream()
                .map(s -> SeasonMapper.toAdminResponse(s, true))
                .toList();
    }

    @Transactional
    public SeasonResponse create(Long seriesId, SeasonRequest request) {
        Series series = seriesRepository.findById(seriesId).orElseThrow(() -> new ResourceNotFoundException("Series"));
        int number = request.seasonNumber() != null ? request.seasonNumber() : seasonRepository.maxSeasonNumber(seriesId) + 1;
        if (seasonRepository.existsBySeries_IdAndSeasonNumber(seriesId, number)) {
            throw new ConflictException("Season " + number + " already exists");
        }
        Season season = new Season();
        season.setSeries(series);
        season.setSeasonNumber(number);
        season.setTitle(blankToNull(request.title()));
        season.setDescription(request.description());
        return SeasonMapper.toAdminResponse(seasonRepository.save(season), true);
    }

    @Transactional
    public SeasonResponse update(Long seasonId, SeasonRequest request) {
        Season season = get(seasonId);
        if (request.seasonNumber() != null && request.seasonNumber() != season.getSeasonNumber()) {
            if (seasonRepository.existsBySeries_IdAndSeasonNumberAndIdNot(season.getSeries().getId(),
                    request.seasonNumber(), seasonId)) {
                throw new ConflictException("Season " + request.seasonNumber() + " already exists");
            }
            season.setSeasonNumber(request.seasonNumber());
        }
        season.setTitle(blankToNull(request.title()));
        season.setDescription(request.description());
        return SeasonMapper.toAdminResponse(season, true);
    }

    @Transactional
    public void delete(Long seasonId) {
        Season season = get(seasonId);
        List<Long> episodeIds = episodeRepository.findIdsBySeasonId(seasonId);
        if (!episodeIds.isEmpty()) {
            watchHistoryRepository.deleteByEpisodeIds(episodeIds);
        }
        episodeRepository.deleteAll(season.getEpisodes());
        seasonRepository.delete(season);
    }

    private Season get(Long id) {
        return seasonRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Season"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
