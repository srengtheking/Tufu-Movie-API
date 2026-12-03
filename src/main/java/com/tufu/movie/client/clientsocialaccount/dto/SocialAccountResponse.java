package com.tufu.movie.client.clientsocialaccount.dto;

import java.time.Instant;

import com.tufu.movie.client.clientsocialaccount.entity.ClientSocialAccount;
import com.tufu.movie.client.clientsocialaccount.enums.SocialProvider;

public record SocialAccountResponse(Long id, SocialProvider provider, String providerEmail, Instant createdAt) {

    public static SocialAccountResponse of(ClientSocialAccount account) {
        return new SocialAccountResponse(account.getId(), account.getProvider(),
                account.getProviderEmail(), account.getCreatedAt());
    }
}
