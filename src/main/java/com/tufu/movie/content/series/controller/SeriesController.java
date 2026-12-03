package com.tufu.movie.content.series.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.common.PageResponse;
import com.tufu.movie.content.episode.dto.EpisodeResponse;
import com.tufu.movie.content.season.dto.SeasonResponse;
import com.tufu.movie.content.season.service.SeasonService;
import com.tufu.movie.content.series.dto.SeriesResponse;
import com.tufu.movie.content.series.service.SeriesService;
import com.tufu.movie.security.Principals;

/** Published series, seasons and episodes. Public; a client token adds viewer fields. */
@RestController
public class SeriesController {

    private final SeriesService seriesService;
    private final SeasonService seasonService;

    public SeriesController(SeriesService seriesService, SeasonService seasonService) {
        this.seriesService = seriesService;
        this.seasonService = seasonService;
    }

    @GetMapping("/series")
    public ResponseEntity<PageResponse<SeriesResponse>> browse(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long genreId,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size) {
        return ResponseEntity.ok(seriesService.browse(q, genreId, sort, page, size, Principals.optionalClientId(jwt)));
    }

    /** Series detail including its seasons and published episodes. */
    @GetMapping("/series/{id}")
    public ResponseEntity<SeriesResponse> get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(seriesService.getPublished(id, Principals.optionalClientId(jwt)));
    }

    @GetMapping("/series/{id}/seasons")
    public ResponseEntity<List<SeasonResponse>> seasons(@PathVariable Long id) {
        return ResponseEntity.ok(seriesService.publishedSeasons(id));
    }

    @GetMapping("/seasons/{id}/episodes")
    public ResponseEntity<List<EpisodeResponse>> episodes(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(seasonService.publishedEpisodes(id, Principals.optionalClientId(jwt)));
    }
}
