package com.tufu.movie.favorite.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.favorite.dto.FavoriteRequest;
import com.tufu.movie.favorite.dto.FavoriteResponse;
import com.tufu.movie.favorite.service.FavoriteService;
import com.tufu.movie.security.Principals;

/** The client's "My List". */
@RestController
@RequestMapping("/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public ResponseEntity<List<FavoriteResponse>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(favoriteService.list(Principals.clientId(jwt)));
    }

    @PostMapping
    public ResponseEntity<FavoriteResponse> add(@AuthenticationPrincipal Jwt jwt, @RequestBody FavoriteRequest request) {
        return ResponseEntity.ok(favoriteService.add(Principals.clientId(jwt), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        favoriteService.remove(Principals.clientId(jwt), id);
        return ResponseEntity.noContent().build();
    }
}
