package com.tufu.movie.client.auth.social;

import com.tufu.movie.client.clientsocialaccount.enums.SocialProvider;

/** Verifies a provider token on the server. Never trust identity data sent by the app itself. */
public interface SocialTokenVerifier {

    /**
     * @throws org.springframework.web.server.ResponseStatusException 401 when the token is
     *         invalid, 400 when the provider is not configured on this server
     */
    SocialIdentity verify(SocialProvider provider, String token);
}
