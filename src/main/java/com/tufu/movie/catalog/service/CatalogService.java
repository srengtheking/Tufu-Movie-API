package com.tufu.movie.catalog.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.catalog.dto.HomeResponse;
import com.tufu.movie.catalog.dto.SearchResponse;
import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.common.ViewerState;
import com.tufu.movie.viewer.service.ViewerStateService;
import com.tufu.movie.content.genre.service.GenreService;
import com.tufu.movie.content.movie.dto.MovieResponse;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.movie.mapper.MovieMapper;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.content.movie.service.MovieService;
import com.tufu.movie.content.series.dto.SeriesResponse;
import com.tufu.movie.content.series.entity.Series;
import com.tufu.movie.content.series.mapper.SeriesMapper;
import com.tufu.movie.content.series.repository.SeriesRepository;
import com.tufu.movie.content.series.service.SeriesService;

@Service
public class CatalogService {

    private final MovieRepository movieRepository;
    private final SeriesRepository seriesRepository;
    private final MovieService movieService;
    private final SeriesService seriesService;
    private final GenreService genreService;
    private final ViewerStateService viewerStateService;

    public CatalogService(
            MovieRepository movieRepository,
            SeriesRepository seriesRepository,
            MovieService movieService,
            SeriesService seriesService,
            GenreService genreService,
            ViewerStateService viewerStateService) {
        this.movieRepository = movieRepository;
        this.seriesRepository = seriesRepository;
        this.movieService = movieService;
        this.seriesService = seriesService;
        this.genreService = genreService;
        this.viewerStateService = viewerStateService;
    }

    @Transactional(readOnly = true)
    public HomeResponse home(Long clientId) {
        List<Movie> newest = movieRepository.findTop12ByStatusOrderByPublishedAtDesc(ContentStatus.PUBLISHED);
        List<Movie> topRated = movieRepository.findTop12ByStatusOrderByRatingDescPublishedAtDesc(ContentStatus.PUBLISHED);
        Movie featured = movieRepository.findFirstByStatusAndFeaturedTrueOrderByPublishedAtDesc(ContentStatus.PUBLISHED)
                .orElse(newest.isEmpty() ? null : newest.getFirst());
        List<Series> series = seriesRepository.findTop12ByStatusOrderByPublishedAtDesc(ContentStatus.PUBLISHED);

        Set<Movie> allMovies = new LinkedHashSet<>(newest);
        allMovies.addAll(topRated);
        if (featured != null) {
            allMovies.add(featured);
        }
        Map<Long, ViewerState> movieState = viewerStateService.forMovies(clientId, new ArrayList<>(allMovies));
        Map<Long, ViewerState> seriesState = viewerStateService.forSeries(clientId, series);

        return new HomeResponse(
                featured == null ? null : MovieMapper.toResponse(featured, movieState.get(featured.getId())),
                topRated.stream().map(m -> MovieMapper.toResponse(m, movieState.get(m.getId()))).toList(),
                newest.stream().map(m -> MovieMapper.toResponse(m, movieState.get(m.getId()))).toList(),
                series.stream().map(s -> SeriesMapper.toResponse(s, seriesState.get(s.getId()))).toList(),
                genreService.findAll());
    }

    /** @param type ALL (default), MOVIE or SERIES */
    @Transactional(readOnly = true)
    public SearchResponse search(String query, Long genreId, String type, int size, Long clientId) {
        String kind = type == null ? "ALL" : type.toUpperCase();
        PageResponse<MovieResponse> movies = "SERIES".equals(kind) ? null
                : movieService.browse(query, genreId, "rating", 0, size, clientId);
        PageResponse<SeriesResponse> series = "MOVIE".equals(kind) ? null
                : seriesService.browse(query, genreId, "rating", 0, size, clientId);
        return new SearchResponse(
                movies == null ? List.of() : movies.content(),
                series == null ? List.of() : series.content(),
                movies == null ? 0 : movies.totalElements(),
                series == null ? 0 : series.totalElements());
    }
}
