package com.tufu.movie.content.series.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.common.ContentStatus;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.common.StatusRequest;
import com.tufu.movie.content.episode.dto.EpisodeRequest;
import com.tufu.movie.content.episode.dto.EpisodeResponse;
import com.tufu.movie.content.episode.service.EpisodeService;
import com.tufu.movie.content.season.dto.SeasonRequest;
import com.tufu.movie.content.season.dto.SeasonResponse;
import com.tufu.movie.content.season.service.SeasonService;
import com.tufu.movie.content.series.dto.SeriesRequest;
import com.tufu.movie.content.series.dto.SeriesResponse;
import com.tufu.movie.content.series.service.SeriesService;

import jakarta.validation.Valid;

/** Series → season → episode management. */
@RestController
@RequestMapping("/admin")
@PreAuthorize("hasAuthority('CONTENT_MANAGE')")
public class AdminSeriesController {

    private final SeriesService seriesService;
    private final SeasonService seasonService;
    private final EpisodeService episodeService;

    public AdminSeriesController(SeriesService seriesService, SeasonService seasonService, EpisodeService episodeService) {
        this.seriesService = seriesService;
        this.seasonService = seasonService;
        this.episodeService = episodeService;
    }

    // ---- Series ----

    @GetMapping("/series")
    public ResponseEntity<PageResponse<SeriesResponse>> search(
            @RequestParam(required = false) ContentStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long genreId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(seriesService.adminSearch(status, q, genreId, page, size));
    }

    /** Series with every season and episode, in any status. */
    @GetMapping("/series/{id}")
    public ResponseEntity<SeriesResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(seriesService.adminGet(id));
    }

    @PostMapping("/series")
    public ResponseEntity<SeriesResponse> create(@Valid @RequestBody SeriesRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(seriesService.create(request));
    }

    @PutMapping("/series/{id}")
    public ResponseEntity<SeriesResponse> update(@PathVariable Long id, @Valid @RequestBody SeriesRequest request) {
        return ResponseEntity.ok(seriesService.update(id, request));
    }

    @PatchMapping("/series/{id}/status")
    public ResponseEntity<SeriesResponse> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return ResponseEntity.ok(seriesService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/series/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        seriesService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Seasons ----

    @GetMapping("/series/{seriesId}/seasons")
    public ResponseEntity<List<SeasonResponse>> seasons(@PathVariable Long seriesId) {
        return ResponseEntity.ok(seasonService.adminList(seriesId));
    }

    @PostMapping("/series/{seriesId}/seasons")
    public ResponseEntity<SeasonResponse> createSeason(@PathVariable Long seriesId,
            @Valid @RequestBody SeasonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(seasonService.create(seriesId, request));
    }

    @PutMapping("/seasons/{id}")
    public ResponseEntity<SeasonResponse> updateSeason(@PathVariable Long id, @Valid @RequestBody SeasonRequest request) {
        return ResponseEntity.ok(seasonService.update(id, request));
    }

    @DeleteMapping("/seasons/{id}")
    public ResponseEntity<Void> deleteSeason(@PathVariable Long id) {
        seasonService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Episodes ----

    @GetMapping("/seasons/{seasonId}/episodes")
    public ResponseEntity<List<EpisodeResponse>> episodes(@PathVariable Long seasonId) {
        return ResponseEntity.ok(episodeService.adminList(seasonId));
    }

    @PostMapping("/seasons/{seasonId}/episodes")
    public ResponseEntity<EpisodeResponse> createEpisode(@PathVariable Long seasonId,
            @Valid @RequestBody EpisodeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(episodeService.create(seasonId, request));
    }

    @GetMapping("/episodes/{id}")
    public ResponseEntity<EpisodeResponse> episode(@PathVariable Long id) {
        return ResponseEntity.ok(episodeService.adminGet(id));
    }

    @PutMapping("/episodes/{id}")
    public ResponseEntity<EpisodeResponse> updateEpisode(@PathVariable Long id, @Valid @RequestBody EpisodeRequest request) {
        return ResponseEntity.ok(episodeService.update(id, request));
    }

    @PatchMapping("/episodes/{id}/status")
    public ResponseEntity<EpisodeResponse> updateEpisodeStatus(@PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {
        return ResponseEntity.ok(episodeService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/episodes/{id}")
    public ResponseEntity<Void> deleteEpisode(@PathVariable Long id) {
        episodeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
