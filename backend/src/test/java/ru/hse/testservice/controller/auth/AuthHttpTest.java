package ru.hse.testservice.controller.auth;

import com.fasterxml.jackson.databind.JsonNode;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import ru.hse.testservice.configuration.JwtConfig;
import ru.hse.testservice.entity.User;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthHttpTest extends AuthHttpTestSupport {
    @Autowired JwtDecoder accessDecoder;
    @Autowired JwtConfig.RefreshTokenCodec refreshTokens;

    @Test
    void registrationStoresBcryptHash() throws Exception {
        credentials("/api/v1/auth/register", "новый_ученик", PASSWORD)
                .andExpect(status().isCreated());

        var saved = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(saved.capture());
        assertEquals("новый_ученик", saved.getValue().getLogin());
        String hash = saved.getValue().getPasswordHash();
        assertNotEquals(PASSWORD, hash);
        assertTrue(hash.startsWith("$2"));
        assertTrue(passwords.matches(PASSWORD, hash));
    }

    @Test
    void duplicateLoginReturnsConflict() throws Exception {
        var constraint = new ConstraintViolationException(
                "Duplicate login", new SQLException(), "uk_app_users_login");
        when(users.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("Duplicate login", constraint));

        credentials("/api/v1/auth/register", LOGIN, PASSWORD)
                .andExpect(status().isConflict());
    }

    @Test
    void registrationRejectsInvalidLoginAndPasswordsOver72Utf8Bytes() throws Exception {
        credentials("/api/v1/auth/register", "bad login", PASSWORD)
                .andExpect(status().isBadRequest());
        credentials("/api/v1/auth/register", LOGIN, "я".repeat(37))
                .andExpect(status().isBadRequest());

        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void loginIssuesAccessAndRefreshWithSeparateLifetimes() throws Exception {
        JsonNode tokens = loginTokens();
        String access = tokens.get("accessToken").asText();
        var accessClaims = accessDecoder.decode(access);
        var refreshClaims = refreshTokens.decoder().decode(tokens.get("refreshToken").asText());

        assertEquals(3600, tokens.get("expiresIn").asInt());
        assertEquals(604800, tokens.get("refreshExpiresIn").asInt());
        assertEquals(accessClaims.getIssuedAt().plusSeconds(3600), accessClaims.getExpiresAt());
        assertEquals(refreshClaims.getIssuedAt().plusSeconds(604800), refreshClaims.getExpiresAt());
        assertEquals(USER_ID.toString(), accessClaims.getSubject());
        assertEquals(USER_ID.toString(), refreshClaims.getSubject());
        profile(access).andExpect(status().isOk()).andExpect(jsonPath("$.login").value(LOGIN));
    }

    @Test
    void wrongPasswordAndUnknownLoginReturnUnauthorized() throws Exception {
        credentials("/api/v1/auth/login", LOGIN, "wrong-password")
                .andExpect(status().isUnauthorized());
        credentials("/api/v1/auth/login", "unknown", PASSWORD)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profileRequiresAccessToken() throws Exception {
        String refreshToken = loginTokens().get("refreshToken").asText();

        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        profile(refreshToken).andExpect(status().isUnauthorized());
    }
}
