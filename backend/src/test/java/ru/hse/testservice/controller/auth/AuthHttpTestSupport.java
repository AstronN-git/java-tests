package ru.hse.testservice.controller.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import ru.hse.testservice.configuration.JwtConfig;
import ru.hse.testservice.configuration.SecurityConfig;
import ru.hse.testservice.controller.AuthController;
import ru.hse.testservice.entity.User;
import ru.hse.testservice.repository.UserRepository;
import ru.hse.testservice.service.AuthService;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, AuthService.class, JwtConfig.class})
abstract class AuthHttpTestSupport {
    static final UUID USER_ID = UUID.fromString("c02c6cdf-456d-45cd-8d35-fb629819c7ad");
    static final String LOGIN = "student";
    static final String PASSWORD = "example-password";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder passwords;
    @MockitoBean UserRepository users;

    @BeforeEach
    void setUpUser() {
        User user = new User(LOGIN, passwords.encode(PASSWORD));
        ReflectionTestUtils.setField(user, "id", USER_ID);
        when(users.findByLogin(LOGIN)).thenReturn(Optional.of(user));
        when(users.findById(USER_ID)).thenReturn(Optional.of(user));
    }

    ResultActions credentials(String path, String login, String password) throws Exception {
        return mvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("login", login, "password", password))));
    }

    JsonNode loginTokens() throws Exception {
        var result = credentials("/api/v1/auth/login", LOGIN, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));
        return responseBody(result);
    }

    ResultActions refresh(String token) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("refreshToken", token))));
    }

    ResultActions profile(String token) throws Exception {
        return mvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    JsonNode responseBody(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }
}
