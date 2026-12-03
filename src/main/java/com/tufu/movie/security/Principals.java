package com.tufu.movie.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

/**
 * Names shared by token issuing and the security rules.
 * <p>
 * Every access token carries {@value #TYPE_CLAIM} = ADMIN or CLIENT. Admin and
 * client ids come from different tables and can collide, so code must never
 * treat a token's subject as an id without checking its type first.
 */
public final class Principals {

    public static final String TYPE_CLAIM = "typ";
    public static final String AUTHORITIES_CLAIM = "authorities";

    /** Granted to every staff account (users table). */
    public static final String ADMIN = "ADMIN";
    /** Granted to every customer account (clients table). */
    public static final String CLIENT = "CLIENT";

    private Principals() {
    }

    public static boolean isClient(Jwt jwt) {
        return jwt != null && CLIENT.equals(jwt.getClaimAsString(TYPE_CLAIM));
    }

    /**
     * The signed-in client's id. Fails with 401 for anonymous callers and 403 for
     * staff tokens.
     */
    public static Long clientId(Jwt jwt) {
        if (jwt == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue");
        }
        if (!isClient(jwt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This endpoint is for client accounts");
        }
        return Long.valueOf(jwt.getSubject());
    }

    /**
     * The client id when a client token is present, otherwise null (anonymous or
     * staff).
     */
    public static Long optionalClientId(Jwt jwt) {
        return isClient(jwt) ? Long.valueOf(jwt.getSubject()) : null;
    }

    public static Long adminId(Jwt jwt) {
        if (jwt == null || !ADMIN.equals(jwt.getClaimAsString(TYPE_CLAIM))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This endpoint is for staff accounts");
        }
        return Long.valueOf(jwt.getSubject());
    }
}
