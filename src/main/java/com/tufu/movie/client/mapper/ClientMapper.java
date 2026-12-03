package com.tufu.movie.client.mapper;

import com.tufu.movie.client.dto.ClientResponse;
import com.tufu.movie.client.entity.Client;
import com.tufu.movie.storage.MediaUrls;

public final class ClientMapper {

    private ClientMapper() {
    }

    public static ClientResponse toResponse(Client client) {
        return new ClientResponse(
                client.getId(),
                client.getUsername(),
                client.getEmail(),
                client.getPhone(),
                MediaUrls.toAbsolute(client.getProfileImage()),
                client.isActive(),
                client.getEmailVerifiedAt() != null,
                client.getPassword() != null,
                client.getCoinBalance(),
                client.getCreatedAt(),
                client.getUpdatedAt());
    }
}
