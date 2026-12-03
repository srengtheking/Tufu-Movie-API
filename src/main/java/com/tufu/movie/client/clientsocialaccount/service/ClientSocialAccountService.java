package com.tufu.movie.client.clientsocialaccount.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.client.auth.social.SocialIdentity;
import com.tufu.movie.client.auth.social.SocialTokenVerifier;
import com.tufu.movie.client.clientsocialaccount.dto.SocialAccountResponse;
import com.tufu.movie.client.clientsocialaccount.dto.SocialTokenRequest;
import com.tufu.movie.client.clientsocialaccount.entity.ClientSocialAccount;
import com.tufu.movie.client.clientsocialaccount.repository.ClientSocialAccountRepository;
import com.tufu.movie.client.entity.Client;
import com.tufu.movie.client.repository.ClientRepository;
import com.tufu.movie.exception.ConflictException;
import com.tufu.movie.exception.ResourceNotFoundException;

/** Links and unlinks provider identities for a signed-in client. */
@Service
public class ClientSocialAccountService {

    private final ClientSocialAccountRepository repository;
    private final ClientRepository clientRepository;
    private final SocialTokenVerifier verifier;

    public ClientSocialAccountService(
            ClientSocialAccountRepository repository,
            ClientRepository clientRepository,
            SocialTokenVerifier verifier) {
        this.repository = repository;
        this.clientRepository = clientRepository;
        this.verifier = verifier;
    }

    @Transactional(readOnly = true)
    public List<SocialAccountResponse> list(Long clientId) {
        return repository.findByClient_IdOrderByCreatedAtAsc(clientId).stream()
                .map(SocialAccountResponse::of)
                .toList();
    }

    /**
     * Links a provider to the signed-in client. The client proved ownership of this account
     * by being signed in, and ownership of the identity through the verified provider token.
     */
    @Transactional
    public SocialAccountResponse link(Long clientId, SocialTokenRequest request) {
        SocialIdentity identity = verifier.verify(request.provider(), request.token());

        var existing = repository.findByProviderAndProviderUserId(identity.provider(), identity.providerUserId());
        if (existing.isPresent()) {
            if (existing.get().getClient().getId().equals(clientId)) {
                return SocialAccountResponse.of(existing.get());
            }
            throw new ConflictException("This " + identity.provider().displayName()
                    + " account is already linked to another Tufu account");
        }
        if (repository.existsByClient_IdAndProvider(clientId, identity.provider())) {
            throw new ConflictException("A different " + identity.provider().displayName()
                    + " account is already linked. Unlink it first.");
        }

        Client client = clientRepository.getReferenceById(clientId);
        return SocialAccountResponse.of(repository.save(newAccount(client, identity)));
    }

    @Transactional
    public void unlink(Long clientId, Long accountId) {
        ClientSocialAccount account = repository.findByIdAndClient_Id(accountId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Linked account"));
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client"));
        if (client.getPassword() == null && repository.countByClient_Id(clientId) <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Set a password before unlinking your only sign-in method");
        }
        repository.delete(account);
    }

    public static ClientSocialAccount newAccount(Client client, SocialIdentity identity) {
        ClientSocialAccount account = new ClientSocialAccount();
        account.setClient(client);
        account.setProvider(identity.provider());
        account.setProviderUserId(identity.providerUserId());
        account.setProviderEmail(identity.email());
        return account;
    }
}
