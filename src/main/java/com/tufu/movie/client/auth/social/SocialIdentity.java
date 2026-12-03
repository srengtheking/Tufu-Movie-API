package com.tufu.movie.client.auth.social;

import com.tufu.movie.client.clientsocialaccount.enums.SocialProvider;

/** A verified identity returned by a social provider. */
public record SocialIdentity(
        SocialProvider provider,
        String providerUserId,
        String email,
        boolean emailVerified,
        String name,
        String picture) {
}
