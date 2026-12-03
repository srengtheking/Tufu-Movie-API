package com.tufu.movie.users.auth.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tufu.movie.users.auth.dto.LoginRequest;
import com.tufu.movie.users.auth.dto.LoginResponse;
import com.tufu.movie.security.token.RefreshToken;
import com.tufu.movie.security.token.SubjectType;
import com.tufu.movie.security.token.TokenPair;
import com.tufu.movie.security.token.TokenService;
import com.tufu.movie.authorization.permission.entity.Permission;
import com.tufu.movie.security.Principals;
import com.tufu.movie.users.entity.User;
import com.tufu.movie.users.mapper.UserMapper;
import com.tufu.movie.users.repository.UserRepository;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String INVALID_CREDENTIALS = "Invalid username or password";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final int maxFailedAttempts;

    /**
     * Compared against when the user does not exist, so a wrong username takes
     * as long as a wrong password and doesn't reveal which accounts exist.
     */
    private final String dummyPasswordHash;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService,
            @Value("${app.auth.max-failed-attempts:5}") int maxFailedAttempts) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.maxFailedAttempts = maxFailedAttempts;
        this.dummyPasswordHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    // Failed-attempt counters must be saved even though we then throw.
    @Override
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public LoginResponse login(LoginRequest request) {
        String identifier = request.username().trim();

        Optional<User> found = identifier.contains("@")
                ? userRepository.findWithPermissionsByEmailIgnoreCaseAndIsDeleteFalse(identifier)
                : userRepository.findWithPermissionsByUsernameAndIsDeleteFalse(identifier);

        if (found.isEmpty()) {
            passwordEncoder.matches(request.password(), dummyPasswordHash);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }

        User user = found.get();
        ensureCanSignIn(user);

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            recordFailedAttempt(user);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }

        if (user.getFailedLogin() != null && user.getFailedLogin() != 0L) {
            user.setFailedLogin(0L);
        }

        return respond(user);
    }

    @Override
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public LoginResponse refresh(String refreshToken) {
        RefreshToken token = tokenService.consume(refreshToken, SubjectType.ADMIN);
        User user = userRepository.findWithPermissionsById(token.getSubjectId())
                .filter(u -> !Boolean.TRUE.equals(u.getIsDelete()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists"));
        ensureCanSignIn(user);
        return respond(user);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        tokenService.revoke(refreshToken);
    }

    private void ensureCanSignIn(User user) {
        if (Boolean.TRUE.equals(user.getIsLocked())) {
            throw new ResponseStatusException(HttpStatus.LOCKED,
                    "Account is locked after too many failed login attempts");
        }
        if (!Boolean.TRUE.equals(user.getEnable())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is disabled");
        }
    }

    private LoginResponse respond(User user) {
        TokenPair tokens = tokenService.issue(SubjectType.ADMIN, user.getId(), user.getUsername(), authoritiesOf(user));
        return new LoginResponse(tokens.accessToken(), tokens.refreshToken(), "Bearer",
                tokens.expiresIn(), UserMapper.toResponse(user));
    }

    private void recordFailedAttempt(User user) {
        long attempts = (user.getFailedLogin() == null ? 0L : user.getFailedLogin()) + 1;
        user.setFailedLogin(attempts);
        if (attempts >= maxFailedAttempts) {
            user.setIsLocked(true);
        }
    }

    /**
     * "ADMIN" for every staff account, plus "ROLE_&lt;role&gt;" and the role's
     * permission codes.
     */
    public static List<String> authoritiesOf(User user) {
        List<String> authorities = new ArrayList<>();
        authorities.add(Principals.ADMIN);
        if (user.getRole() != null) {
            authorities.add("ROLE_" + user.getRole().getName());
            user.getRole().getPermissions().stream()
                    .map(Permission::getCode)
                    .forEach(authorities::add);
        }
        return authorities;
    }
}
