package ru.hse.testservice.controller.tests;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.hse.testservice.configuration.SecurityConfig;
import ru.hse.testservice.controller.TestController;
import ru.hse.testservice.repository.TestDefinitionRepository;
import ru.hse.testservice.service.TestService;

import java.util.UUID;

import static org.mockito.Mockito.when;

@WebMvcTest(TestController.class)
@Import({SecurityConfig.class, TestService.class})
abstract class TestHttpTestSupport {
    static final UUID AUTHOR_ID = UUID.fromString("c02c6cdf-456d-45cd-8d35-fb629819c7ad");
    static final UUID TEST_ID = UUID.fromString("3f3bd9be-4b9e-4e8f-a784-42910e527da7");
    static final String ACCESS_TOKEN = "test-access-token";

    @Autowired MockMvc mvc;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean TestDefinitionRepository tests;

    @BeforeEach
    void authenticateAuthor() {
        authenticate(ACCESS_TOKEN, AUTHOR_ID);
    }

    void authenticate(String token, UUID userId) {
        when(jwtDecoder.decode(token)).thenReturn(Jwt.withTokenValue(token)
                .header("alg", "HS256")
                .subject(userId.toString())
                .build());
    }
}
