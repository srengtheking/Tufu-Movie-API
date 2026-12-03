package com.tufu.movie.client.service;

import java.time.Instant;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.security.token.SubjectType;
import com.tufu.movie.security.token.TokenService;
import com.tufu.movie.client.auth.service.ClientAuthServiceImpl;
import com.tufu.movie.client.auth.service.EmailTokenService;
import com.tufu.movie.client.clientsocialaccount.repository.ClientSocialAccountRepository;
import com.tufu.movie.client.dto.ChangePasswordRequest;
import com.tufu.movie.client.dto.ClientResponse;
import com.tufu.movie.client.dto.ClientUpdateRequest;
import com.tufu.movie.client.entity.Client;
import com.tufu.movie.client.mapper.ClientMapper;
import com.tufu.movie.client.repository.ClientRepository;
import com.tufu.movie.common.PageResponse;
import com.tufu.movie.common.Pages;
import com.tufu.movie.exception.ConflictException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.storage.MediaUrls;

@Service
public class ClientServiceImpl implements ClientService {

    private final ClientRepository clientRepository;
    private final ClientSocialAccountRepository socialAccountRepository;
    private final EmailTokenService emailTokenService;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;

    public ClientServiceImpl(
            ClientRepository clientRepository,
            ClientSocialAccountRepository socialAccountRepository,
            EmailTokenService emailTokenService,
            TokenService tokenService,
            PasswordEncoder passwordEncoder) {
        this.clientRepository = clientRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.emailTokenService = emailTokenService;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public ClientResponse getProfile(Long clientId) {
        return ClientMapper.toResponse(get(clientId));
    }

    @Override
    @Transactional
    public ClientResponse updateProfile(Long clientId, ClientUpdateRequest request) {
        Client client = get(clientId);

        if (request.username() != null) {
            if (request.username().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name cannot be empty");
            }
            client.setUsername(request.username().trim());
        }
        if (request.phone() != null) {
            client.setPhone(request.phone().isBlank() ? null : request.phone().trim());
        }
        if (request.profileImage() != null) {
            client.setProfileImage(MediaUrls.toStored(request.profileImage()));
        }

        boolean emailChanged = false;
        if (request.email() != null && !request.email().isBlank()) {
            String email = ClientAuthServiceImpl.normalizeEmail(request.email());
            if (!email.equals(client.getEmail())) {
                if (clientRepository.existsByEmailAndIdNot(email, clientId)) {
                    throw new ConflictException("An account with this email already exists");
                }
                client.setEmail(email);
                client.setEmailVerifiedAt(null);
                emailChanged = true;
            }
        }

        if (emailChanged) {
            emailTokenService.sendVerification(client);
        }
        return ClientMapper.toResponse(client);
    }

    @Override
    @Transactional
    public void changePassword(Long clientId, ChangePasswordRequest request) {
        Client client = get(clientId);
        if (client.getPassword() != null) {
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), client.getPassword())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
            }
        } else if (client.getEmail() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Add an email address before setting a password");
        }
        client.setPassword(passwordEncoder.encode(request.newPassword()));
    }

    @Override
    @Transactional
    public void deleteAccount(Long clientId) {
        Client client = get(clientId);
        Instant now = Instant.now();
        client.setDeletedAt(now);
        client.setActive(false);
        // Free the email for a future sign-up and drop personal data. Purchases and
        // payment records stay for accounting, linked to the anonymized row.
        client.setEmail(null);
        client.setPhone(null);
        client.setPassword(null);
        client.setProfileImage(null);
        client.setUsername("Deleted user");
        socialAccountRepository.deleteAll(socialAccountRepository.findByClient_IdOrderByCreatedAtAsc(clientId));
        tokenService.revokeAll(SubjectType.CLIENT, clientId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ClientResponse> search(String query, int page, int size) {
        return PageResponse.of(
                clientRepository.search(Pages.likePattern(query),
                        Pages.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))),
                ClientMapper::toResponse);
    }

    @Override
    @Transactional
    public ClientResponse setActive(Long clientId, boolean active) {
        Client client = get(clientId);
        client.setActive(active);
        if (!active) {
            tokenService.revokeAll(SubjectType.CLIENT, clientId);
        }
        return ClientMapper.toResponse(client);
    }

    private Client get(Long clientId) {
        return clientRepository.findById(clientId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Client"));
    }
}
