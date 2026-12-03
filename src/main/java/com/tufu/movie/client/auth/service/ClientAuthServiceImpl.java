package com.tufu.movie.client.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.security.token.RefreshToken;
import com.tufu.movie.security.token.SubjectType;
import com.tufu.movie.security.token.TokenPair;
import com.tufu.movie.security.token.TokenService;
import com.tufu.movie.client.auth.dto.AuthResponse;
import com.tufu.movie.client.auth.dto.ClientLoginRequest;
import com.tufu.movie.client.auth.dto.RegisterRequest;
import com.tufu.movie.client.auth.dto.ResetPasswordRequest;
import com.tufu.movie.client.auth.entity.EmailToken;
import com.tufu.movie.client.auth.social.SocialIdentity;
import com.tufu.movie.client.auth.social.SocialTokenVerifier;
import com.tufu.movie.client.clientsocialaccount.dto.SocialTokenRequest;
import com.tufu.movie.client.clientsocialaccount.entity.ClientSocialAccount;
import com.tufu.movie.client.clientsocialaccount.repository.ClientSocialAccountRepository;
import com.tufu.movie.client.clientsocialaccount.service.ClientSocialAccountService;
import com.tufu.movie.client.entity.Client;
import com.tufu.movie.client.mapper.ClientMapper;
import com.tufu.movie.client.repository.ClientRepository;
import com.tufu.movie.exception.ConflictException;
import com.tufu.movie.exception.ResourceNotFoundException;
import com.tufu.movie.security.Principals;

@Service
public class ClientAuthServiceImpl implements ClientAuthService {

    private static final String INVALID_CREDENTIALS = "Incorrect email or password";
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final ClientRepository clientRepository;
    private final ClientSocialAccountRepository socialAccountRepository;
    private final SocialTokenVerifier socialTokenVerifier;
    private final EmailTokenService emailTokenService;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final int maxFailedAttempts;
    private final String dummyPasswordHash;

    public ClientAuthServiceImpl(
            ClientRepository clientRepository,
            ClientSocialAccountRepository socialAccountRepository,
            SocialTokenVerifier socialTokenVerifier,
            EmailTokenService emailTokenService,
            TokenService tokenService,
            PasswordEncoder passwordEncoder,
            @Value("${app.auth.max-failed-attempts:5}") int maxFailedAttempts) {
        this.clientRepository = clientRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.socialTokenVerifier = socialTokenVerifier;
        this.emailTokenService = emailTokenService;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.maxFailedAttempts = maxFailedAttempts;
        this.dummyPasswordHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (clientRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        Client client = new Client();
        client.setUsername(request.username().trim());
        client.setEmail(email);
        client.setPassword(passwordEncoder.encode(request.password()));
        client = clientRepository.save(client);

        // Verification policy: the account works right away; the email shows as unverified until confirmed.
        emailTokenService.sendVerification(client);
        return respond(client, true);
    }

    // Failed-attempt counters must be saved even though we then throw.
    @Override
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse login(ClientLoginRequest request) {
        Client client = clientRepository.findByEmail(normalizeEmail(request.email()))
                .filter(c -> !c.isDeleted())
                .orElse(null);

        if (client == null || client.getPassword() == null) {
            passwordEncoder.matches(request.password(), dummyPasswordHash);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }

        Instant now = Instant.now();
        if (client.getLockedUntil() != null && client.getLockedUntil().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.LOCKED,
                    "Too many failed attempts. Try again in a few minutes or reset your password.");
        }

        if (!passwordEncoder.matches(request.password(), client.getPassword())) {
            client.setFailedLogin(client.getFailedLogin() + 1);
            if (client.getFailedLogin() >= maxFailedAttempts) {
                client.setLockedUntil(now.plus(LOCK_DURATION));
                client.setFailedLogin(0);
            }
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }

        ensureActive(client);
        client.setFailedLogin(0);
        client.setLockedUntil(null);
        return respond(client, false);
    }

    /**
     * Finds the client linked to the provider identity, or creates one. An existing account
     * with the same email is never linked automatically: matching email strings don't prove
     * the person owns that account. They must sign in and link from their profile instead.
     */
    @Override
    @Transactional
    public AuthResponse socialLogin(SocialTokenRequest request) {
        SocialIdentity identity = socialTokenVerifier.verify(request.provider(), request.token());

        var linked = socialAccountRepository.findByProviderAndProviderUserId(identity.provider(), identity.providerUserId());
        if (linked.isPresent()) {
            Client client = linked.get().getClient();
            if (client.isDeleted()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "This account has been deleted");
            }
            ensureActive(client);
            return respond(client, false);
        }

        if (identity.email() != null && clientRepository.existsByEmail(identity.email())) {
            throw new ConflictException("An account with this email already exists. Sign in with your password, then link "
                    + identity.provider().displayName() + " from your profile.");
        }

        Client client = new Client();
        client.setUsername(displayName(identity, request.name()));
        if (identity.email() != null && identity.emailVerified()) {
            client.setEmail(identity.email());
            client.setEmailVerifiedAt(Instant.now());
        }
        client.setProfileImage(identity.picture());
        client = clientRepository.save(client);

        ClientSocialAccount account = ClientSocialAccountService.newAccount(client, identity);
        socialAccountRepository.save(account);
        return respond(client, true);
    }

    @Override
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse refresh(String refreshToken) {
        RefreshToken token = tokenService.consume(refreshToken, SubjectType.CLIENT);
        Client client = clientRepository.findById(token.getSubjectId())
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists"));
        ensureActive(client);
        return respond(client, false);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        tokenService.revoke(refreshToken);
    }

    @Override
    @Transactional
    public void verifyEmail(String rawToken) {
        EmailToken token = emailTokenService.redeem(rawToken, EmailToken.Purpose.VERIFY_EMAIL);
        Client client = token.getClient();
        // The client may have changed their email since this link was sent.
        if (!token.getEmail().equals(client.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This link was sent to a previous email address. Request a new one.");
        }
        if (client.getEmailVerifiedAt() == null) {
            client.setEmailVerifiedAt(Instant.now());
        }
    }

    @Override
    @Transactional
    public void resendVerification(Long clientId) {
        Client client = clientRepository.findById(clientId).orElseThrow(() -> new ResourceNotFoundException("Client"));
        if (client.getEmail() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add an email address first");
        }
        if (client.getEmailVerifiedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your email is already verified");
        }
        emailTokenService.sendVerification(client);
    }

    /** Always succeeds, so the response doesn't reveal which emails have accounts. */
    @Override
    @Transactional
    public void forgotPassword(String email) {
        clientRepository.findByEmail(normalizeEmail(email))
                .filter(c -> !c.isDeleted() && c.isActive())
                .ifPresent(emailTokenService::sendPasswordReset);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        EmailToken token = emailTokenService.redeem(request.token(), EmailToken.Purpose.RESET_PASSWORD);
        Client client = token.getClient();
        client.setPassword(passwordEncoder.encode(request.newPassword()));
        client.setFailedLogin(0);
        client.setLockedUntil(null);
        // Receiving the reset link proves control of the inbox.
        if (client.getEmailVerifiedAt() == null && token.getEmail().equals(client.getEmail())) {
            client.setEmailVerifiedAt(Instant.now());
        }
        tokenService.revokeAll(SubjectType.CLIENT, client.getId());
    }

    private void ensureActive(Client client) {
        if (!client.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account has been suspended");
        }
    }

    private AuthResponse respond(Client client, boolean newAccount) {
        TokenPair tokens = tokenService.issue(SubjectType.CLIENT, client.getId(), client.getUsername(),
                List.of(Principals.CLIENT));
        return new AuthResponse(tokens.accessToken(), tokens.refreshToken(), "Bearer", tokens.expiresIn(),
                ClientMapper.toResponse(client), newAccount);
    }

    private static String displayName(SocialIdentity identity, String requestedName) {
        if (identity.name() != null && !identity.name().isBlank()) {
            return truncate(identity.name().trim());
        }
        if (requestedName != null && !requestedName.isBlank()) {
            return truncate(requestedName.trim());
        }
        if (identity.email() != null) {
            return truncate(identity.email().substring(0, identity.email().indexOf('@')));
        }
        return "Tufu member";
    }

    private static String truncate(String value) {
        return value.length() > 100 ? value.substring(0, 100) : value;
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
