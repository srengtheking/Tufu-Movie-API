package com.tufu.movie.client.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.client.dto.ClientResponse;
import com.tufu.movie.client.dto.ClientStatusRequest;
import com.tufu.movie.client.service.ClientService;
import com.tufu.movie.common.PageResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/admin/clients")
@PreAuthorize("hasAuthority('CLIENT_MANAGE')")
public class AdminClientController {

    private final ClientService clientService;

    public AdminClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<ClientResponse>> search(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(clientService.search(q, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClientResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(clientService.getProfile(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ClientResponse> setStatus(@PathVariable Long id,
            @Valid @RequestBody ClientStatusRequest request) {
        return ResponseEntity.ok(clientService.setActive(id, request.active()));
    }
}
