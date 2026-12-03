package com.tufu.movie.viewer.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.common.ViewerState;
import com.tufu.movie.favorite.entity.Favorite;
import com.tufu.movie.favorite.repository.FavoriteRepository;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.wallet.repository.PurchaseRepository;
import com.tufu.movie.watchhistory.entity.WatchHistory;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

/**
 * Per-viewer facts about titles (owned, in My List, resume position), loaded in
 * a few
 * queries per page rather than per title. Also the single place that decides
 * access.
 */
@Service
public class ViewerStateService {

    private final PurchaseRepository purchaseRepository;
    private final FavoriteRepository favoriteRepository;
    private final WatchHistoryRepository watchHistoryRepository;

    public ViewerStateService(
            PurchaseRepository purchaseRepository,
            FavoriteRepository favoriteRepository,
            WatchHistoryRepository watchHistoryRepository) {
        this.purchaseRepository = purchaseRepository;
        this.favoriteRepository = favoriteRepository;
        this.watchHistoryRepository = watchHistoryRepository;
    }

    @Transactional(readOnly = true)
    public boolean canWatch(Long clientId, Movie movie) {
        return movie.isFree()
                || (clientId != null && purchaseRepository.existsByClient_IdAndMovie_Id(clientId, movie.getId()));
    }

    @Transactional(readOnly = true)
    public boolean canWatch(Long clientId, Series series) {
        return series.isFree()
                || (clientId != null && purchaseRepository.existsByClient_IdAndSeries_Id(clientId, series.getId()));
    }

    /** Viewer state per movie id. Empty for anonymous callers. */
    @Transactional(readOnly = true)
    public Map<Long, ViewerState> forMovies(Long clientId, Collection<Movie> movies) {
        Map<Long, ViewerState> result = new HashMap<>();
        if (clientId == null || movies.isEmpty()) {
            return result;
        }
        List<Long> ids = movies.stream().map(Movie::getId).toList();
        Set<Long> owned = new HashSet<>(purchaseRepository.findOwnedMovieIds(clientId, ids));
        Map<Long, Long> favorites = new HashMap<>();
        for (Favorite f : favoriteRepository.findForMovies(clientId, ids)) {
            favorites.put(f.getMovie().getId(), f.getId());
        }
        Map<Long, Integer> progress = new HashMap<>();
        for (WatchHistory h : watchHistoryRepository.findForMovies(clientId, ids)) {
            progress.put(h.getMovie().getId(), h.isCompleted() ? 0 : h.getProgressSeconds());
        }
        for (Movie movie : movies) {
            result.put(movie.getId(), new ViewerState(
                    movie.isFree() || owned.contains(movie.getId()),
                    favorites.get(movie.getId()),
                    progress.get(movie.getId())));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Map<Long, ViewerState> forSeries(Long clientId, Collection<Series> seriesList) {
        Map<Long, ViewerState> result = new HashMap<>();
        if (clientId == null || seriesList.isEmpty()) {
            return result;
        }
        List<Long> ids = seriesList.stream().map(Series::getId).toList();
        Set<Long> owned = new HashSet<>(purchaseRepository.findOwnedSeriesIds(clientId, ids));
        Map<Long, Long> favorites = new HashMap<>();
        for (Favorite f : favoriteRepository.findForSeries(clientId, ids)) {
            favorites.put(f.getSeries().getId(), f.getId());
        }
        for (Series series : seriesList) {
            result.put(series.getId(), new ViewerState(
                    series.isFree() || owned.contains(series.getId()),
                    favorites.get(series.getId()),
                    null));
        }
        return result;
    }

    public ViewerState forMovie(Long clientId, Movie movie) {
        return forMovies(clientId, List.of(movie)).get(movie.getId());
    }

    public ViewerState forOneSeries(Long clientId, Series series) {
        return forSeries(clientId, List.of(series)).get(series.getId());
    }

    /** Resume position per episode id. */
    @Transactional(readOnly = true)
    public Map<Long, Integer> episodeProgress(Long clientId, Collection<Long> episodeIds) {
        Map<Long, Integer> result = new HashMap<>();
        if (clientId == null || episodeIds.isEmpty()) {
            return result;
        }
        for (WatchHistory h : watchHistoryRepository.findForEpisodes(clientId, episodeIds)) {
            result.put(h.getEpisode().getId(), h.isCompleted() ? 0 : h.getProgressSeconds());
        }
        return result;
    }
}
