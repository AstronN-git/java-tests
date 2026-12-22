package ru.hse.testservice.controller.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import ru.hse.testservice.configuration.JwtConfig;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RefreshHttpTest extends AuthHttpTestSupport {
    @Autowired JwtEncoder accessEncoder;
    @Autowired JwtDecoder accessDecoder;
    @Autowired JwtConfig.RefreshTokenCodec refreshTokens;

    @Test
    void accessTokenCannotBeUsedToRefresh() throws Exception {
        refresh(loginTokens().get("accessToken").asText())
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredAccessCanBeReplacedWithTheSameRefreshToken() throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String expiredAccess = token(accessEncoder, now.minusSeconds(3700), now.minusSeconds(100));
        profile(expiredAccess).andExpect(status().isUnauthorized());
        String refreshToken = loginTokens().get("refreshToken").asText();

        var result = refresh(refreshToken)
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.refreshToken").doesNotExist());

        profile(responseBody(result).get("accessToken").asText())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(LOGIN));
        refresh(refreshToken).andExpect(status().isOk());
    }

    @Test
    void refreshRejectsExpiredTokenAndMissingUser() throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String expired = token(refreshTokens.encoder(), now.minusSeconds(600), now.minusSeconds(5));
        refresh(expired).andExpect(status().isUnauthorized());

        String valid = loginTokens().get("refreshToken").asText();
        when(users.findById(USER_ID)).thenReturn(Optional.empty());
        refresh(valid).andExpect(status().isUnauthorized());
    }

    @Test
    void accessIssuedByRefreshEndsAtTheRefreshDeadline() throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant deadline = now.plusSeconds(120);
        String refreshToken = token(refreshTokens.encoder(), now, deadline);

        var result = refresh(refreshToken).andExpect(status().isOk());
        String access = responseBody(result).get("accessToken").asText();

        assertEquals(deadline, accessDecoder.decode(access).getExpiresAt());
    }

    private String token(JwtEncoder encoder, Instant issuedAt, Instant expiresAt) {
        var claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject(USER_ID.toString())
                .claim("login", LOGIN)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
