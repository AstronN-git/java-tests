package ru.hse.testservice.service;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.hse.testservice.configuration.JwtConfig;
import ru.hse.testservice.entity.User;
import ru.hse.testservice.generated.model.AccessToken;
import ru.hse.testservice.generated.model.Credentials;
import ru.hse.testservice.generated.model.LoginResponse;
import ru.hse.testservice.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AuthService {
    private static final int TOKEN_LIFETIME_SECONDS = 3600;
    private static final int REFRESH_LIFETIME_SECONDS = 7 * 24 * 3600;

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;
    private final JwtConfig.RefreshTokenCodec refreshTokens;
    private final String missingUserHash;

    AuthService(UserRepository users, PasswordEncoder passwords, JwtEncoder tokens,
                JwtConfig.RefreshTokenCodec refreshTokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.missingUserHash = passwords.encode(UUID.randomUUID().toString());
    }

    public void register(Credentials credentials) {
        validateCredentials(credentials);
        try {
            users.saveAndFlush(new User(credentials.getLogin(), passwords.encode(credentials.getPassword())));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && User.LOGIN_UNIQUE_CONSTRAINT.equals(violation.getConstraintName())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Login is already taken");
            }
            throw exception;
        }
    }

    public LoginResponse login(Credentials credentials) {
        validateCredentials(credentials);
        var result = users.findByLogin(credentials.getLogin());
        String hash = result.map(User::getPasswordHash).orElse(missingUserHash);
        if (!passwords.matches(credentials.getPassword(), hash) || result.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect login or password");
        }

        User user = result.orElseThrow();
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String refreshToken = issueToken(refreshTokens.encoder(), user, now, REFRESH_LIFETIME_SECONDS);
        String accessToken = issueToken(tokens, user, now, TOKEN_LIFETIME_SECONDS);
        return new LoginResponse(accessToken, TOKEN_LIFETIME_SECONDS, refreshToken, REFRESH_LIFETIME_SECONDS);
    }

    public AccessToken refresh(String refreshToken) {
        Jwt refresh;
        UUID userId;
        try {
            refresh = refreshTokens.decoder().decode(refreshToken);
            String subject = refresh.getSubject();
            if (subject == null) {
                throw invalidRefreshToken();
            }
            userId = UUID.fromString(subject);
        } catch (JwtException | IllegalArgumentException exception) {
            throw invalidRefreshToken();
        }

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = refresh.getExpiresAt();
        if (expiresAt == null || !expiresAt.isAfter(now)) {
            throw invalidRefreshToken();
        }

        User user = users.findById(userId).orElseThrow(AuthService::invalidRefreshToken);
        int expiresIn = (int) Math.min(TOKEN_LIFETIME_SECONDS, Duration.between(now, expiresAt).toSeconds());
        return new AccessToken(issueToken(tokens, user, now, expiresIn), expiresIn);
    }

    private static ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
    }

    private static String issueToken(JwtEncoder encoder, User user, Instant now, int lifetimeSeconds) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject(user.getId().toString())
                .claim("login", user.getLogin())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(lifetimeSeconds))
                .build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private static void validateCredentials(Credentials credentials) {
        String login = credentials.getLogin();
        if (!StandardCharsets.UTF_8.newEncoder().canEncode(login)
                || login.codePoints().anyMatch(character -> Character.isWhitespace(character)
                        || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid login");
        }

        String password = credentials.getPassword();
        if (password.indexOf('\0') >= 0
                || !StandardCharsets.UTF_8.newEncoder().canEncode(password)
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid password");
        }
    }
}
