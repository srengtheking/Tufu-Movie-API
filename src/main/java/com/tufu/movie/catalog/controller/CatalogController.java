package com.tufu.movie.catalog.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.catalog.dto.HomeResponse;
import com.tufu.movie.catalog.dto.SearchResponse;
import com.tufu.movie.catalog.service.CatalogService;
import com.tufu.movie.security.Principals;

@RestController
@RequestMapping("/catalog")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/home")
    public ResponseEntity<HomeResponse> home(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(catalogService.home(Principals.optionalClientId(jwt)));
    }

    /** Movies and series matching a title search and/or genre. */
    @GetMapping("/search")
    public ResponseEntity<SearchResponse> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long genreId,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "40") int size) {
        return ResponseEntity.ok(catalogService.search(q, genreId, type, size, Principals.optionalClientId(jwt)));
    }
}
