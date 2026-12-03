package com.tufu.movie.content.movie.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.common.PageResponse;
import com.tufu.movie.content.movie.dto.MovieResponse;
import com.tufu.movie.content.movie.service.MovieService;
import com.tufu.movie.security.Principals;

/** Published movies. Public; a client token adds {@code viewer}. */
@RestController
@RequestMapping("/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    /** @param sort newest (default), rating, title or year */
    @GetMapping
    public ResponseEntity<PageResponse<MovieResponse>> browse(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long genreId,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size) {
        return ResponseEntity.ok(movieService.browse(q, genreId, sort, page, size, Principals.optionalClientId(jwt)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MovieResponse> get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(movieService.getPublished(id, Principals.optionalClientId(jwt)));
    }

    @GetMapping("/{id}/similar")
    public ResponseEntity<List<MovieResponse>> similar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(movieService.similar(id, Principals.optionalClientId(jwt)));
    }
}
