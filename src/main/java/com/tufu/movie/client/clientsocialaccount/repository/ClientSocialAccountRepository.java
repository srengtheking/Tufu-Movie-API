package com.tufu.movie.client.clientsocialaccount.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.tufu.movie.client.clientsocialaccount.entity.ClientSocialAccount;
import com.tufu.movie.client.clientsocialaccount.enums.SocialProvider;

public interface ClientSocialAccountRepository extends JpaRepository<ClientSocialAccount, Long> {

    @EntityGraph(attributePaths = "client")
    Optional<ClientSocialAccount> findByProviderAndProviderUserId(SocialProvider provider, String providerUserId);

    List<ClientSocialAccount> findByClient_IdOrderByCreatedAtAsc(Long clientId);

    Optional<ClientSocialAccount> findByIdAndClient_Id(Long id, Long clientId);

    boolean existsByClient_IdAndProvider(Long clientId, SocialProvider provider);

    long countByClient_Id(Long clientId);
}
