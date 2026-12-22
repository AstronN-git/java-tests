package ru.hse.testservice.controller.tests;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import ru.hse.testservice.entity.TestDefinition;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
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
        when(tests.saveAndFlush(any())).thenAnswer(invocation -> {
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
        verify(tests).saveAndFlush(saved.capture());
        assertEquals(AUTHOR_ID, saved.getValue().getAuthorId());
        assertEquals("География", saved.getValue().getTitle());
        assertTrue(saved.getValue().getInviteCode().matches("[0-9A-F]{12}"));
        assertEquals(List.of(
                new TestDefinition.Question("Столица Италии?", List.of("Венеция", "Рим"), 2),
                new TestDefinition.Question("Столица Франции?", List.of("Париж", "Лион"), 1)
        ), saved.getValue().getQuestions());
    }

    @Test
    void retriesCreationWhenTheGeneratedInviteCodeAlreadyExists() throws Exception {
        var collision = new DataIntegrityViolationException("Duplicate invite code", new ConstraintViolationException(
                "Duplicate invite code", new SQLException(), "uk_tests_invite_code"));
        when(tests.saveAndFlush(any())).thenThrow(collision).thenAnswer(invocation -> {
            TestDefinition test = invocation.getArgument(0);
            ReflectionTestUtils.setField(test, "id", TEST_ID);
            return test;
        });

        mvc.perform(post("/api/v1/tests")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TEST_BODY.formatted(2)))
                .andExpect(status().isCreated());

        var saved = ArgumentCaptor.forClass(TestDefinition.class);
        verify(tests, times(2)).saveAndFlush(saved.capture());
        assertNotEquals(saved.getAllValues().get(0), saved.getAllValues().get(1));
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
