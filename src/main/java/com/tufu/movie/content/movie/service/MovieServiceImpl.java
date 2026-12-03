package com.tufu.movie.content.movie.service;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.common.Pages;
import com.tufu.movie.common.ViewerState;
import com.tufu.movie.exception.ConflictException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.favorite.repository.FavoriteRepository;
import com.tufu.movie.viewer.service.ViewerStateService;
import com.tufu.movie.content.ContentRules;
import com.tufu.movie.content.genre.entity.Genre;
import com.tufu.movie.content.genre.service.GenreService;
import com.tufu.movie.content.movie.dto.MovieRequest;
import com.tufu.movie.content.movie.dto.MovieResponse;
import com.tufu.movie.content.movie.entity.Movie;
import com.tufu.movie.content.movie.mapper.MovieMapper;
import com.tufu.movie.content.movie.repository.MovieRepository;
import com.tufu.movie.storage.MediaUrls;
import com.tufu.movie.storage.service.StorageService;
import com.tufu.movie.wallet.repository.PurchaseRepository;
import com.tufu.movie.watchhistory.repository.WatchHistoryRepository;

@Service
public class MovieServiceImpl implements MovieService {

    private final MovieRepository movieRepository;
    private final GenreService genreService;
    private final StorageService storageService;
    private final ViewerStateService viewerStateService;
    private final PurchaseRepository purchaseRepository;
    private final FavoriteRepository favoriteRepository;
    private final WatchHistoryRepository watchHistoryRepository;

    public MovieServiceImpl(
            MovieRepository movieRepository,
            GenreService genreService,
            StorageService storageService,
            ViewerStateService viewerStateService,
            PurchaseRepository purchaseRepository,
            FavoriteRepository favoriteRepository,
            WatchHistoryRepository watchHistoryRepository) {
        this.movieRepository = movieRepository;
        this.genreService = genreService;
        this.storageService = storageService;
        this.viewerStateService = viewerStateService;
        this.purchaseRepository = purchaseRepository;
        this.favoriteRepository = favoriteRepository;
        this.watchHistoryRepository = watchHistoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MovieResponse> browse(String query, Long genreId, String sort, int page, int size, Long clientId) {
        Page<Movie> result = movieRepository.search(ContentStatus.PUBLISHED, Pages.likePattern(query), genreId,
                Pages.of(page, size, publicSort(sort)));
        Map<Long, ViewerState> viewer = viewerStateService.forMovies(clientId, result.getContent());
        return PageResponse.of(result, m -> MovieMapper.toResponse(m, viewer.get(m.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public MovieResponse getPublished(Long id, Long clientId) {
        Movie movie = published(id);
        return MovieMapper.toResponse(movie, viewerStateService.forMovie(clientId, movie));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovieResponse> similar(Long id, Long clientId) {
        Movie movie = published(id);
        List<Long> genreIds = movie.getGenres().stream().map(Genre::getId).toList();
        List<Movie> movies = genreIds.isEmpty()
                ? movieRepository.findTop12ByStatusOrderByRatingDescPublishedAtDesc(ContentStatus.PUBLISHED).stream()
                        .filter(m -> !m.getId().equals(id)).toList()
                : movieRepository.findSimilar(ContentStatus.PUBLISHED, id, genreIds, PageRequest.of(0, 12));
        Map<Long, ViewerState> viewer = viewerStateService.forMovies(clientId, movies);
        return movies.stream().map(m -> MovieMapper.toResponse(m, viewer.get(m.getId()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MovieResponse> adminSearch(ContentStatus status, String query, Long genreId, int page, int size) {
        return PageResponse.of(
                movieRepository.search(status, Pages.likePattern(query), genreId,
                        Pages.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"))),
                MovieMapper::toAdminResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public MovieResponse adminGet(Long id) {
        return MovieMapper.toAdminResponse(get(id));
    }

    @Override
    @Transactional
    public MovieResponse create(MovieRequest request) {
        Movie movie = new Movie();
        apply(movie, request);
        return MovieMapper.toAdminResponse(movieRepository.save(movie));
    }

    @Override
    @Transactional
    public MovieResponse update(Long id, MovieRequest request) {
        Movie movie = get(id);
        apply(movie, request);
        return MovieMapper.toAdminResponse(movie);
    }

    @Override
    @Transactional
    public MovieResponse updateStatus(Long id, ContentStatus status) {
        Movie movie = get(id);
        movie.setPublishedAt(ContentRules.applyStatus(status, movie.hasVideo(), movie.getPublishedAt(), "movie"));
        movie.setStatus(status);
        return MovieMapper.toAdminResponse(movie);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Movie movie = get(id);
        if (purchaseRepository.existsByMovie_Id(id)) {
            throw new ConflictException("Clients have bought this movie. Archive it instead of deleting.");
        }
        favoriteRepository.deleteByMovieId(id);
        watchHistoryRepository.deleteByMovieId(id);
        movieRepository.delete(movie);
    }

    private void apply(Movie movie, MovieRequest request) {
        movie.setTitle(request.title().trim());
        movie.setDescription(request.description());
        movie.setReleaseYear(request.releaseYear());
        movie.setDurationMinutes(request.durationMinutes());
        movie.setAgeRating(blankToNull(request.ageRating()));
        movie.setRating(request.rating());
        movie.setPosterUrl(MediaUrls.toStored(request.posterUrl()));
        movie.setBackdropUrl(MediaUrls.toStored(request.backdropUrl()));
        movie.setTrailerUrl(ContentRules.externalUrl(request.trailerUrl(), "Trailer URL"));
        movie.setVideoAssetKey(ContentRules.videoAssetKey(request.videoAssetKey(), storageService));
        movie.setVideoUrl(ContentRules.externalUrl(request.videoUrl(), "Video URL"));
        movie.setPrice(request.price() == null ? 0 : request.price());
        movie.setFeatured(Boolean.TRUE.equals(request.featured()));
        movie.setGenres(genreService.resolve(request.genreIds()));

        ContentStatus status = request.status() == null ? movie.getStatus() : request.status();
        movie.setPublishedAt(ContentRules.applyStatus(status, movie.hasVideo(), movie.getPublishedAt(), "movie"));
        movie.setStatus(status);
    }

    private Movie get(Long id) {
        return movieRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Movie"));
    }

    private Movie published(Long id) {
        return movieRepository.findByIdAndStatus(id, ContentStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Movie"));
    }

    /** newest (default), rating, title, year. */
    static Sort publicSort(String sort) {
        return switch (sort == null ? "" : sort) {
            case "rating" -> Sort.by(Sort.Order.desc("rating").nullsLast(), Sort.Order.desc("publishedAt"));
            case "title" -> Sort.by("title");
            case "year" -> Sort.by(Sort.Order.desc("releaseYear").nullsLast(), Sort.Order.asc("title"));
            default -> Sort.by(Sort.Direction.DESC, "publishedAt");
        };
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
