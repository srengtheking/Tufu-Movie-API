package com.tufu.movie.client.auth.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.security.token.Tokens;
import com.tufu.movie.client.auth.entity.EmailToken;
import com.tufu.movie.client.auth.repository.EmailTokenRepository;
import com.tufu.movie.client.entity.Client;
import com.tufu.movie.email.service.EmailService;

/** Creates, emails and redeems single-use verification and password-reset links. */
@Service
public class EmailTokenService {

    private final EmailTokenRepository repository;
    private final EmailService emailService;
    private final Duration verifyTtl;
    private final Duration resetTtl;

    public EmailTokenService(
            EmailTokenRepository repository,
            EmailService emailService,
            @Value("${app.auth.email-token-ttl:24h}") Duration verifyTtl,
            @Value("${app.auth.reset-token-ttl:1h}") Duration resetTtl) {
        this.repository = repository;
        this.emailService = emailService;
        this.verifyTtl = verifyTtl;
        this.resetTtl = resetTtl;
    }

    @Transactional
    public void sendVerification(Client client) {
        if (client.getEmail() == null) {
            return;
        }
        String raw = create(client, EmailToken.Purpose.VERIFY_EMAIL, verifyTtl);
        emailService.sendVerification(client.getEmail(), client.getUsername(), raw);
    }

    @Transactional
    public void sendPasswordReset(Client client) {
        String raw = create(client, EmailToken.Purpose.RESET_PASSWORD, resetTtl);
        emailService.sendPasswordReset(client.getEmail(), client.getUsername(), raw);
    }

    /** Marks the token used and returns it. Fails with 400 when invalid, used or expired. */
    @Transactional
    public EmailToken redeem(String rawToken, EmailToken.Purpose purpose) {
        Instant now = Instant.now();
        EmailToken token = repository.findByTokenHashAndPurpose(Tokens.sha256(rawToken), purpose)
                .filter(t -> t.getUsedAt() == null && t.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This link is invalid or has expired. Request a new one."));
        token.setUsedAt(now);
        return token;
    }

    private String create(Client client, EmailToken.Purpose purpose, Duration ttl) {
        Instant now = Instant.now();
        repository.invalidateAll(client.getId(), purpose, now);

        String raw = Tokens.random();
        EmailToken token = new EmailToken();
        token.setClient(client);
        token.setPurpose(purpose);
        token.setTokenHash(Tokens.sha256(raw));
        token.setEmail(client.getEmail());
        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(ttl));
        repository.save(token);
        return raw;
    }
}
