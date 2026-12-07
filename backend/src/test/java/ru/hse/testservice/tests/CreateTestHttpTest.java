package ru.hse.testservice.tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import ru.hse.testservice.SecurityConfig;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TestController.class)
@Import({SecurityConfig.class, TestService.class})
class CreateTestHttpTest {
    private static final UUID AUTHOR_ID = UUID.fromString("c02c6cdf-456d-45cd-8d35-fb629819c7ad");
    private static final UUID TEST_ID = UUID.fromString("3f3bd9be-4b9e-4e8f-a784-42910e527da7");
    private static final String ACCESS_TOKEN = "test-access-token";
    private static final String TEST_BODY = """
            {
                "title": " География ",
                "questions": [
                    {"statement": "Столица Италии?", "options": ["Венеция", "Рим"], "correctAnswer": %d},
                    {"statement": "Столица Франции?", "options": ["Париж", "Лион"], "correctAnswer": 1}
                ]
            }
            """;

    @Autowired MockMvc mvc;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean TestDefinitionRepository tests;

    @BeforeEach
    void authenticateAuthor() {
        when(jwtDecoder.decode(ACCESS_TOKEN)).thenReturn(Jwt.withTokenValue(ACCESS_TOKEN)
                .header("alg", "HS256")
                .subject(AUTHOR_ID.toString())
                .build());
    }

    @Test
    void createsTestForTheAuthenticatedAuthorWithOrderedQuestionsAndOptions() throws Exception {
        when(tests.save(any())).thenAnswer(invocation -> {
            TestDefinition test = invocation.getArgument(0);
            ReflectionTestUtils.setField(test, "id", TEST_ID);
            return test;
        });

        mvc.perform(post("/api/v1/tests")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TEST_BODY.formatted(2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(TEST_ID.toString()));

        var saved = ArgumentCaptor.forClass(TestDefinition.class);
        verify(tests).save(saved.capture());
        assertEquals(AUTHOR_ID, saved.getValue().getAuthorId());
        assertEquals("География", saved.getValue().getTitle());
        assertEquals(List.of(
                new TestDefinition.Question("Столица Италии?", List.of("Венеция", "Рим"), 2),
                new TestDefinition.Question("Столица Франции?", List.of("Париж", "Лион"), 1)
        ), saved.getValue().getQuestions());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 3})
    void rejectsCorrectAnswerOutsideTheOptions(int correctAnswer) throws Exception {
        mvc.perform(post("/api/v1/tests")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TEST_BODY.formatted(correctAnswer)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tests);
    }

    @Test
    void rejectsBlankOptions() throws Exception {
        mvc.perform(post("/api/v1/tests")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TEST_BODY.formatted(2).replace("Венеция", " ")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tests);
    }

    @Test
    void rejectsAnonymousRequests() throws Exception {
        mvc.perform(post("/api/v1/tests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TEST_BODY.formatted(2)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(tests);
    }
}
