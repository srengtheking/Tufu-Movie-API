package com.tufu.movie.content.movie.service;

import java.util.List;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.content.movie.dto.MovieRequest;
import com.tufu.movie.content.movie.dto.MovieResponse;

public interface MovieService {

    // Public catalog (published only). clientId may be null.

    PageResponse<MovieResponse> browse(String query, Long genreId, String sort, int page, int size, Long clientId);

    MovieResponse getPublished(Long id, Long clientId);

    List<MovieResponse> similar(Long id, Long clientId);

    // Admin

    PageResponse<MovieResponse> adminSearch(ContentStatus status, String query, Long genreId, int page, int size);

    MovieResponse adminGet(Long id);

    MovieResponse create(MovieRequest request);

    MovieResponse update(Long id, MovieRequest request);

    MovieResponse updateStatus(Long id, ContentStatus status);

    void delete(Long id);
}
