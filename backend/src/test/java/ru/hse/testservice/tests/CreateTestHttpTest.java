package ru.hse.testservice.tests;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CreateTestHttpTest extends TestHttpTestSupport {
    private static final String TEST_BODY = """
            {
                "title": " География ",
                "questions": [
                    {"statement": "Столица Италии?", "options": ["Венеция", "Рим"], "correctAnswer": %d},
                    {"statement": "Столица Франции?", "options": ["Париж", "Лион"], "correctAnswer": 1}
                ]
            }
            """;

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
