package com.tufu.movie.content.series.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.common.Pages;
import com.tufu.movie.common.ViewerState;
import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.exception.ConflictException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.favorite.repository.FavoriteRepository;
import com.tufu.movie.viewer.service.ViewerStateService;
import com.tufu.movie.content.ContentRules;
import com.tufu.movie.content.episode.entity.Episode;
import com.tufu.movie.content.episode.repository.EpisodeRepository;
import com.tufu.movie.content.genre.service.GenreService;
import com.tufu.movie.content.season.dto.SeasonResponse;
import com.tufu.movie.content.season.entity.Season;
import com.tufu.movie.content.season.mapper.SeasonMapper;
import com.tufu.movie.content.season.repository.SeasonRepository;
import com.tufu.movie.content.series.dto.SeriesRequest;
import com.tufu.movie.content.series.dto.SeriesResponse;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.content.series.mapper.SeriesMapper;
import com.tufu.movie.content.series.repository.SeriesRepository;
import com.tufu.movie.storage.MediaUrls;
import com.tufu.movie.wallet.repository.PurchaseRepository;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

@Service
public class SeriesService {

    private final SeriesRepository seriesRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final GenreService genreService;
    private final ViewerStateService viewerStateService;
    private final PurchaseRepository purchaseRepository;
    private final FavoriteRepository favoriteRepository;
    private final WatchHistoryRepository watchHistoryRepository;

    public SeriesService(
            SeriesRepository seriesRepository,
            SeasonRepository seasonRepository,
            EpisodeRepository episodeRepository,
            GenreService genreService,
            ViewerStateService viewerStateService,
            PurchaseRepository purchaseRepository,
            FavoriteRepository favoriteRepository,
            WatchHistoryRepository watchHistoryRepository) {
        this.seriesRepository = seriesRepository;
        this.seasonRepository = seasonRepository;
        this.episodeRepository = episodeRepository;
        this.genreService = genreService;
        this.viewerStateService = viewerStateService;
        this.purchaseRepository = purchaseRepository;
        this.favoriteRepository = favoriteRepository;
        this.watchHistoryRepository = watchHistoryRepository;
    }

    // ---- Public ----

    @Transactional(readOnly = true)
    public PageResponse<SeriesResponse> browse(String query, Long genreId, String sort, int page, int size, Long clientId) {
        Page<Series> result = seriesRepository.search(ContentStatus.PUBLISHED, Pages.likePattern(query), genreId,
                Pages.of(page, size, publicSort(sort)));
        Map<Long, ViewerState> viewer = viewerStateService.forSeries(clientId, result.getContent());
        return PageResponse.of(result, s -> SeriesMapper.toResponse(s, viewer.get(s.getId())));
    }

    @Transactional(readOnly = true)
    public SeriesResponse getPublished(Long id, Long clientId) {
        Series series = published(id);
        List<Long> episodeIds = series.getSeasons().stream()
                .flatMap(s -> s.getEpisodes().stream())
                .filter(Episode::isPublished)
                .map(Episode::getId)
                .toList();
        return SeriesMapper.toDetailResponse(series,
                viewerStateService.forOneSeries(clientId, series),
                viewerStateService.episodeProgress(clientId, episodeIds));
    }

    @Transactional(readOnly = true)
    public List<SeasonResponse> publishedSeasons(Long seriesId) {
        Series series = published(seriesId);
        return series.getSeasons().stream()
                .map(s -> SeasonMapper.toResponse(s, false, Map.of()))
                .filter(s -> s.episodeCount() > 0)
                .toList();
    }

    // ---- Admin ----

    @Transactional(readOnly = true)
    public PageResponse<SeriesResponse> adminSearch(ContentStatus status, String query, Long genreId, int page, int size) {
        return PageResponse.of(
                seriesRepository.search(status, Pages.likePattern(query), genreId,
                        Pages.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"))),
                s -> SeriesMapper.toAdminResponse(s, false));
    }

    @Transactional(readOnly = true)
    public SeriesResponse adminGet(Long id) {
        return SeriesMapper.toAdminResponse(get(id), true);
    }

    @Transactional
    public SeriesResponse create(SeriesRequest request) {
        Series series = new Series();
        apply(series, request);
        series = seriesRepository.save(series);
        return SeriesMapper.toAdminResponse(series, true);
    }

    @Transactional
    public SeriesResponse update(Long id, SeriesRequest request) {
        Series series = get(id);
        apply(series, request);
        return SeriesMapper.toAdminResponse(series, true);
    }

    @Transactional
    public SeriesResponse updateStatus(Long id, ContentStatus status) {
        Series series = get(id);
        setStatus(series, status);
        return SeriesMapper.toAdminResponse(series, true);
    }

    @Transactional
    public void delete(Long id) {
        Series series = get(id);
        if (purchaseRepository.existsBySeries_Id(id)) {
            throw new ConflictException("Clients have bought this series. Archive it instead of deleting.");
        }
        List<Long> episodeIds = episodeRepository.findIdsBySeriesId(id);
        if (!episodeIds.isEmpty()) {
            watchHistoryRepository.deleteByEpisodeIds(episodeIds);
        }
        favoriteRepository.deleteBySeriesId(id);
        List<Season> seasons = new ArrayList<>(series.getSeasons());
        for (Season season : seasons) {
            episodeRepository.deleteAll(season.getEpisodes());
        }
        seasonRepository.deleteAll(seasons);
        seriesRepository.delete(series);
    }

    private void apply(Series series, SeriesRequest request) {
        series.setTitle(request.title().trim());
        series.setDescription(request.description());
        series.setReleaseYear(request.releaseYear());
        series.setAgeRating(request.ageRating() == null || request.ageRating().isBlank() ? null : request.ageRating().trim());
        series.setRating(request.rating());
        series.setPosterUrl(MediaUrls.toStored(request.posterUrl()));
        series.setBackdropUrl(MediaUrls.toStored(request.backdropUrl()));
        series.setTrailerUrl(ContentRules.externalUrl(request.trailerUrl(), "Trailer URL"));
        series.setPrice(request.price() == null ? 0 : request.price());
        series.setFeatured(Boolean.TRUE.equals(request.featured()));
        series.setGenres(genreService.resolve(request.genreIds()));
        if (request.status() != null && request.status() != series.getStatus()) {
            setStatus(series, request.status());
        }
    }

    /** A series can only be published once it has at least one published episode. */
    private void setStatus(Series series, ContentStatus status) {
        if (status == ContentStatus.PUBLISHED) {
            boolean hasEpisode = series.getId() != null
                    && episodeRepository.countBySeriesAndStatus(series.getId(), ContentStatus.PUBLISHED) > 0;
            if (!hasEpisode) {
                throw new BadRequestException("Publish at least one episode before publishing the series");
            }
            if (series.getPublishedAt() == null) {
                series.setPublishedAt(java.time.Instant.now());
            }
        }
        series.setStatus(status);
    }

    private Series get(Long id) {
        return seriesRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Series"));
    }

    private Series published(Long id) {
        return seriesRepository.findByIdAndStatus(id, ContentStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Series"));
    }

    private static Sort publicSort(String sort) {
        return switch (sort == null ? "" : sort) {
            case "rating" -> Sort.by(Sort.Order.desc("rating").nullsLast(), Sort.Order.desc("publishedAt"));
            case "title" -> Sort.by("title");
            case "year" -> Sort.by(Sort.Order.desc("releaseYear").nullsLast(), Sort.Order.asc("title"));
            default -> Sort.by(Sort.Direction.DESC, "publishedAt");
        };
    }
}
