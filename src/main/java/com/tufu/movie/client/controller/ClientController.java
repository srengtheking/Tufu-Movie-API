package com.tufu.movie.client.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.tufu.movie.client.clientsocialaccount.dto.SocialAccountResponse;
import com.tufu.movie.client.clientsocialaccount.dto.SocialTokenRequest;
import com.tufu.movie.client.clientsocialaccount.service.ClientSocialAccountService;
import com.tufu.movie.client.dto.ChangePasswordRequest;
import com.tufu.movie.client.dto.ClientResponse;
import com.tufu.movie.client.dto.ClientUpdateRequest;
import com.tufu.movie.client.service.ClientService;
import com.tufu.movie.security.Principals;
import com.tufu.movie.storage.MediaKind;
import com.tufu.movie.storage.dto.FileUploadResponse;
import com.tufu.movie.storage.service.StorageService;

import jakarta.validation.Valid;

/** The signed-in client's own account. */
@RestController
@RequestMapping("/clients/me")
public class ClientController {

    private final ClientService clientService;
    private final ClientSocialAccountService socialAccountService;
    private final StorageService storageService;

    public ClientController(ClientService clientService, ClientSocialAccountService socialAccountService,
            StorageService storageService) {
        this.clientService = clientService;
        this.socialAccountService = socialAccountService;
        this.storageService = storageService;
    }

    @GetMapping
    public ResponseEntity<ClientResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(clientService.getProfile(Principals.clientId(jwt)));
    }

    @PutMapping
    public ResponseEntity<ClientResponse> update(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ClientUpdateRequest request) {
        return ResponseEntity.ok(clientService.updateProfile(Principals.clientId(jwt), request));
    }

    /** Multipart {@code file}: a JPEG, PNG, WebP or GIF up to 10 MB. */
    @PostMapping(path = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ClientResponse> uploadAvatar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file) {
        Long clientId = Principals.clientId(jwt);
        FileUploadResponse upload = storageService.store(file, MediaKind.IMAGE);
        return ResponseEntity.ok(clientService.updateProfile(clientId,
                new ClientUpdateRequest(null, null, null, upload.path())));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request) {
        clientService.changePassword(Principals.clientId(jwt), request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt) {
        clientService.deleteAccount(Principals.clientId(jwt));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/social-accounts")
    public ResponseEntity<List<SocialAccountResponse>> socialAccounts(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(socialAccountService.list(Principals.clientId(jwt)));
    }

    @PostMapping("/social-accounts")
    public ResponseEntity<SocialAccountResponse> link(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SocialTokenRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(socialAccountService.link(Principals.clientId(jwt), request));
    }

    @DeleteMapping("/social-accounts/{id}")
    public ResponseEntity<Void> unlink(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        socialAccountService.unlink(Principals.clientId(jwt), id);
        return ResponseEntity.noContent().build();
    }
}
