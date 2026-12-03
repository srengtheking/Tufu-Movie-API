package com.tufu.movie.watchhistory.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.common.PageResponse;
import com.tufu.movie.security.Principals;
import com.tufu.movie.watchhistory.dto.ProgressRequest;
import com.tufu.movie.watchhistory.dto.WatchHistoryResponse;
import com.tufu.movie.watchhistory.service.WatchHistoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/watch-history")
public class WatchHistoryController {

    private final WatchHistoryService historyService;

    public WatchHistoryController(WatchHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<WatchHistoryResponse>> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(historyService.list(Principals.clientId(jwt), page, size));
    }

    @PutMapping("/progress")
    public ResponseEntity<WatchHistoryResponse> progress(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProgressRequest request) {
        return ResponseEntity.ok(historyService.saveProgress(Principals.clientId(jwt), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        historyService.remove(Principals.clientId(jwt), id);
        return ResponseEntity.noContent().build();
    }
}
