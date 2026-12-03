package com.tufu.movie.playback.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.playback.dto.PlaybackResponse;
import com.tufu.movie.playback.service.PlaybackService;
import com.tufu.movie.security.Principals;

/**
 * 402 with {@code code=PURCHASE_REQUIRED} when the client must buy the title
 * first.
 */
@RestController
@RequestMapping("/playback")
public class PlaybackController {

    private final PlaybackService playbackService;

    public PlaybackController(PlaybackService playbackService) {
        this.playbackService = playbackService;
    }

    @PostMapping("/movies/{id}")
    public ResponseEntity<PlaybackResponse> movie(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(playbackService.movie(Principals.clientId(jwt), id));
    }

    @PostMapping("/episodes/{id}")
    public ResponseEntity<PlaybackResponse> episode(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(playbackService.episode(Principals.clientId(jwt), id));
    }
}
