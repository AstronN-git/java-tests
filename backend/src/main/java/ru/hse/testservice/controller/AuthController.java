package ru.hse.testservice.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RestController;
import ru.hse.testservice.generated.api.AuthApi;
import ru.hse.testservice.generated.model.AccessToken;
import ru.hse.testservice.generated.model.Credentials;
import ru.hse.testservice.generated.model.CurrentUser;
import ru.hse.testservice.generated.model.LoginResponse;
import ru.hse.testservice.generated.model.RefreshRequest;
import ru.hse.testservice.service.AuthService;

@RestController
public class AuthController implements AuthApi {
    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @Override
    public ResponseEntity<Void> register(Credentials credentials) {
        auth.register(credentials);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Override
    public ResponseEntity<LoginResponse> login(Credentials credentials) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(auth.login(credentials));
    }

    @Override
    public ResponseEntity<AccessToken> refresh(RefreshRequest refreshRequest) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(auth.refresh(refreshRequest.getRefreshToken()));
    }

    @Override
    public ResponseEntity<CurrentUser> getCurrentUser() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return ResponseEntity.ok(new CurrentUser(jwt.getClaimAsString("login")));
    }
}
