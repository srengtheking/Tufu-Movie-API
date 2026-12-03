package com.tufu.movie.client.auth.social;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.client.clientsocialaccount.enums.SocialProvider;

/**
 * Google and Apple: the app sends an OpenID Connect ID token, verified here against the
 * provider's published signing keys, issuer and our client ids (audience).
 * <p>
 * Facebook: the app sends a user access token, checked with Graph API {@code debug_token}
 * to confirm it was issued to our app, then used to read the profile.
 */
@Component
public class ProviderSocialTokenVerifier implements SocialTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(ProviderSocialTokenVerifier.class);
    private static final String INVALID = "Could not verify your %s sign-in. Please try again.";

    private static final String GOOGLE_JWKS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> GOOGLE_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");
    private static final String APPLE_JWKS = "https://appleid.apple.com/auth/keys";
    private static final Set<String> APPLE_ISSUERS = Set.of("https://appleid.apple.com");

    private final List<String> googleClientIds;
    private final List<String> appleClientIds;
    private final String facebookAppId;
    private final String facebookAppSecret;
    private final RestClient graph = RestClient.create("https://graph.facebook.com/v19.0");
    private final Map<SocialProvider, JwtDecoder> decoders = new ConcurrentHashMap<>();

    public ProviderSocialTokenVerifier(
            @Value("${app.social.google-client-ids:}") String googleClientIds,
            @Value("${app.social.apple-client-ids:}") String appleClientIds,
            @Value("${app.social.facebook-app-id:}") String facebookAppId,
            @Value("${app.social.facebook-app-secret:}") String facebookAppSecret) {
        this.googleClientIds = split(googleClientIds);
        this.appleClientIds = split(appleClientIds);
        this.facebookAppId = facebookAppId == null ? "" : facebookAppId.trim();
        this.facebookAppSecret = facebookAppSecret == null ? "" : facebookAppSecret.trim();
    }

    @Override
    public SocialIdentity verify(SocialProvider provider, String token) {
        return switch (provider) {
            case GOOGLE -> verifyIdToken(provider, token, GOOGLE_JWKS, GOOGLE_ISSUERS, googleClientIds);
            case APPLE -> verifyIdToken(provider, token, APPLE_JWKS, APPLE_ISSUERS, appleClientIds);
            case FACEBOOK -> verifyFacebook(token);
        };
    }

    private SocialIdentity verifyIdToken(SocialProvider provider, String token, String jwksUri,
            Set<String> issuers, List<String> audiences) {
        if (audiences.isEmpty()) {
            throw notConfigured(provider);
        }
        JwtDecoder decoder = decoders.computeIfAbsent(provider, p -> decoder(jwksUri, issuers, audiences));
        Jwt jwt;
        try {
            jwt = decoder.decode(token);
        } catch (JwtException e) {
            log.info("Rejected {} ID token: {}", provider, e.getMessage());
            throw invalid(provider);
        }
        String email = jwt.getClaimAsString("email");
        return new SocialIdentity(
                provider,
                jwt.getSubject(),
                email == null ? null : email.toLowerCase(),
                isTrue(jwt.getClaims().get("email_verified")),
                jwt.getClaimAsString("name"),
                jwt.getClaimAsString("picture"));
    }

    private static JwtDecoder decoder(String jwksUri, Set<String> issuers, List<String> audiences) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwksUri)
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        OAuth2TokenValidator<Jwt> issuer = jwt -> jwt.getIssuer() != null && issuers.contains(jwt.getIssuer().toString())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Unexpected issuer", null));
        OAuth2TokenValidator<Jwt> audience = jwt -> jwt.getAudience() != null
                && jwt.getAudience().stream().anyMatch(audiences::contains)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Unexpected audience", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), issuer, audience));
        return decoder;
    }

    @SuppressWarnings("unchecked")
    private SocialIdentity verifyFacebook(String token) {
        if (facebookAppId.isEmpty() || facebookAppSecret.isEmpty()) {
            throw notConfigured(SocialProvider.FACEBOOK);
        }
        try {
            Map<String, Object> debug = graph.get()
                    .uri(b -> b.path("/debug_token")
                            .queryParam("input_token", token)
                            .queryParam("access_token", facebookAppId + "|" + facebookAppSecret)
                            .build())
                    .retrieve()
                    .body(Map.class);
            Map<String, Object> data = debug == null ? null : (Map<String, Object>) debug.get("data");
            if (data == null || !isTrue(data.get("is_valid")) || !facebookAppId.equals(String.valueOf(data.get("app_id")))) {
                throw invalid(SocialProvider.FACEBOOK);
            }
            Map<String, Object> me = graph.get()
                    .uri(b -> b.path("/me")
                            .queryParam("fields", "id,name,email")
                            .queryParam("access_token", token)
                            .build())
                    .retrieve()
                    .body(Map.class);
            if (me == null || me.get("id") == null || !String.valueOf(me.get("id")).equals(String.valueOf(data.get("user_id")))) {
                throw invalid(SocialProvider.FACEBOOK);
            }
            Object email = me.get("email");
            return new SocialIdentity(
                    SocialProvider.FACEBOOK,
                    String.valueOf(me.get("id")),
                    email == null ? null : email.toString().toLowerCase(),
                    // Facebook only returns confirmed emails.
                    email != null,
                    me.get("name") == null ? null : me.get("name").toString(),
                    null);
        } catch (RestClientException e) {
            log.info("Rejected Facebook token: {}", e.getMessage());
            throw invalid(SocialProvider.FACEBOOK);
        }
    }

    private static boolean isTrue(Object value) {
        return value instanceof Boolean b ? b : "true".equalsIgnoreCase(String.valueOf(value));
    }

    private static List<String> split(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private static ResponseStatusException invalid(SocialProvider provider) {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID.formatted(provider.displayName()));
    }

    private static ResponseStatusException notConfigured(SocialProvider provider) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                provider.displayName() + " sign-in is not available yet");
    }
}
