package com.tufu.movie.security.token;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.security.Principals;

/**
 * Issues short-lived access tokens (JWT) and long-lived refresh tokens (opaque,
 * stored hashed).
 * <p>
 * Refresh tokens rotate: each use revokes the presented token and returns a new
 * one.
 * Presenting a token that was already revoked means it leaked or was replayed,
 * so every
 * session of that account is revoked.
 */
@Service
public class TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);
    private static final String INVALID_REFRESH = "Session expired. Please sign in again.";

    private final JwtEncoder jwtEncoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public TokenService(
            JwtEncoder jwtEncoder,
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.jwt.expiration:1h}") Duration accessTtl,
            @Value("${app.jwt.refresh-expiration:30d}") Duration refreshTtl) {
        this.jwtEncoder = jwtEncoder;
        this.refreshTokenRepository = refreshTokenRepository;
        this.accessTtl = accessTtl;
        this.refreshTtl = refreshTtl;
    }

    @Transactional
    public TokenPair issue(SubjectType type, Long subjectId, String displayName, List<String> authorities) {
        return new TokenPair(
                accessToken(type, subjectId, displayName, authorities),
                newRefreshToken(type, subjectId),
                accessTtl.toSeconds());
    }

    /**
     * Validates and revokes the presented refresh token, returning its owner.
     * The caller re-loads the account (it may have been disabled) and calls
     * {@link #issue}.
     */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public RefreshToken consume(String rawToken, SubjectType expectedType) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH);
        }
        Instant now = Instant.now();
        RefreshToken token = refreshTokenRepository.findByTokenHash(Tokens.sha256(rawToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH));

        if (token.getSubjectType() != expectedType) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH);
        }
        if (token.getRevokedAt() != null) {
            log.warn("Reuse of revoked refresh token for {} {}; revoking all sessions",
                    token.getSubjectType(), token.getSubjectId());
            refreshTokenRepository.revokeAll(token.getSubjectType(), token.getSubjectId(), now);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH);
        }
        if (!token.isActive(now)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH);
        }
        token.setRevokedAt(now);
        return token;
    }

    /**
     * Revokes one refresh session. Unknown tokens are ignored so logout is
     * idempotent.
     */
    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(Tokens.sha256(rawToken))
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(token -> token.setRevokedAt(Instant.now()));
    }

    @Transactional
    public void revokeAll(SubjectType type, Long subjectId) {
        refreshTokenRepository.revokeAll(type, subjectId, Instant.now());
    }

    private String accessToken(SubjectType type, Long subjectId, String displayName, List<String> authorities) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("tufu-movie")
                .subject(String.valueOf(subjectId))
                .issuedAt(now)
                .expiresAt(now.plus(accessTtl))
                .claim(Principals.TYPE_CLAIM, type.name())
                .claim("name", displayName == null ? "" : displayName)
                .claim(Principals.AUTHORITIES_CLAIM, authorities)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String newRefreshToken(SubjectType type, Long subjectId) {
        String raw = Tokens.random();
        RefreshToken token = new RefreshToken();
        token.setTokenHash(Tokens.sha256(raw));
        token.setSubjectType(type);
        token.setSubjectId(subjectId);
        token.setCreatedAt(Instant.now());
        token.setExpiresAt(token.getCreatedAt().plus(refreshTtl));
        refreshTokenRepository.save(token);
        return raw;
    }
}
