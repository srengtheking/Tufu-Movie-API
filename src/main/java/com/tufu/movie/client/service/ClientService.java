package com.tufu.movie.client.service;

import com.tufu.movie.client.dto.ChangePasswordRequest;
import com.tufu.movie.client.dto.ClientResponse;
import com.tufu.movie.client.dto.ClientUpdateRequest;
import com.tufu.movie.common.PageResponse;

public interface ClientService {

    ClientResponse getProfile(Long clientId);

    ClientResponse updateProfile(Long clientId, ClientUpdateRequest request);

    void changePassword(Long clientId, ChangePasswordRequest request);

    /** Deactivates the account, removes personal data and signs out every session. */
    void deleteAccount(Long clientId);

    PageResponse<ClientResponse> search(String query, int page, int size);

    ClientResponse setActive(Long clientId, boolean active);
}
