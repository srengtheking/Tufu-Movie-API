package com.tufu.movie.favorite.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.client.repository.ClientRepository;
import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.ViewerState;
import com.tufu.movie.exception.BadRequestException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.favorite.dto.FavoriteRequest;
import com.tufu.movie.favorite.dto.FavoriteResponse;
import com.tufu.movie.favorite.entity.Favorite;
import com.tufu.movie.favorite.repository.FavoriteRepository;
import com.tufu.movie.viewer.service.ViewerStateService;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.movie.mapper.MovieMapper;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.content.series.mapper.SeriesMapper;
import com.tufu.movie.content.series.repository.SeriesRepository;

@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final ClientRepository clientRepository;
    private final MovieRepository movieRepository;
    private final SeriesRepository seriesRepository;
    private final ViewerStateService viewerStateService;

    public FavoriteService(
            FavoriteRepository favoriteRepository,
            ClientRepository clientRepository,
            MovieRepository movieRepository,
            SeriesRepository seriesRepository,
            ViewerStateService viewerStateService) {
        this.favoriteRepository = favoriteRepository;
        this.clientRepository = clientRepository;
        this.movieRepository = movieRepository;
        this.seriesRepository = seriesRepository;
        this.viewerStateService = viewerStateService;
    }

    /** My List, newest first. Titles that were unpublished since are hidden. */
    @Transactional(readOnly = true)
    public List<FavoriteResponse> list(Long clientId) {
        List<Favorite> favorites = favoriteRepository.findByClient_IdOrderByCreatedAtDesc(clientId).stream()
                .filter(f -> f.getMovie() != null ? f.getMovie().isPublished() : f.getSeries().isPublished())
                .toList();
        Map<Long, ViewerState> movieState = viewerStateService.forMovies(clientId,
                favorites.stream().map(Favorite::getMovie).filter(Objects::nonNull).toList());
        Map<Long, ViewerState> seriesState = viewerStateService.forSeries(clientId,
                favorites.stream().map(Favorite::getSeries).filter(Objects::nonNull).toList());
        return favorites.stream()
                .map(f -> f.getMovie() != null
                        ? toResponse(f, movieState.get(f.getMovie().getId()))
                        : toResponse(f, seriesState.get(f.getSeries().getId())))
                .toList();
    }

    /** Adds a title. Adding one that is already in the list returns the existing entry. */
    @Transactional
    public FavoriteResponse add(Long clientId, FavoriteRequest request) {
        if ((request.movieId() == null) == (request.seriesId() == null)) {
            throw new BadRequestException("Choose a movie or a series");
        }
        if (request.movieId() != null) {
            Movie movie = movieRepository.findByIdAndStatus(request.movieId(), ContentStatus.PUBLISHED)
                    .orElseThrow(() -> new ResourceNotFoundException("Movie"));
            Favorite favorite = favoriteRepository.findByClient_IdAndMovie_Id(clientId, movie.getId())
                    .orElseGet(() -> {
                        Favorite f = new Favorite();
                        f.setClient(clientRepository.getReferenceById(clientId));
                        f.setMovie(movie);
                        return favoriteRepository.save(f);
                    });
            return toResponse(favorite, viewerStateService.forMovie(clientId, movie));
        }
        Series series = seriesRepository.findByIdAndStatus(request.seriesId(), ContentStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Series"));
        Favorite favorite = favoriteRepository.findByClient_IdAndSeries_Id(clientId, series.getId())
                .orElseGet(() -> {
                    Favorite f = new Favorite();
                    f.setClient(clientRepository.getReferenceById(clientId));
                    f.setSeries(series);
                    return favoriteRepository.save(f);
                });
        return toResponse(favorite, viewerStateService.forOneSeries(clientId, series));
    }

    @Transactional
    public void remove(Long clientId, Long favoriteId) {
        Favorite favorite = favoriteRepository.findByIdAndClient_Id(favoriteId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Favorite"));
        favoriteRepository.delete(favorite);
    }

    private static FavoriteResponse toResponse(Favorite f, ViewerState state) {
        return f.getMovie() != null
                ? new FavoriteResponse(f.getId(), "MOVIE", MovieMapper.toResponse(f.getMovie(), state), null, f.getCreatedAt())
                : new FavoriteResponse(f.getId(), "SERIES", null, SeriesMapper.toResponse(f.getSeries(), state), f.getCreatedAt());
    }
}
