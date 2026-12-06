package ru.hse.testservice.auth;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.hse.testservice.generated.model.AccessToken;
import ru.hse.testservice.generated.model.Credentials;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

@Service
class AuthService {
    private static final int TOKEN_LIFETIME_SECONDS = 3600;

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;
    private final String missingUserHash;

    AuthService(UserRepository users, PasswordEncoder passwords, JwtEncoder tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.missingUserHash = passwords.encode(UUID.randomUUID().toString());
    }

    void register(Credentials credentials) {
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

    AccessToken login(Credentials credentials) {
        validateCredentials(credentials);
        var result = users.findByLogin(credentials.getLogin());
        String hash = result.map(User::getPasswordHash).orElse(missingUserHash);
        if (!passwords.matches(credentials.getPassword(), hash) || result.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect login or password");
        }

        User user = result.orElseThrow();
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject(user.getId().toString())
                .claim("login", user.getLogin())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(TOKEN_LIFETIME_SECONDS))
                .build();
        String token = tokens.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AccessToken(token, TOKEN_LIFETIME_SECONDS);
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
