package ru.hse.testservice.controller.tests;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import ru.hse.testservice.entity.TestDefinition;
import ru.hse.testservice.repository.TestDefinitionRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ManageTestsHttpTest extends TestHttpTestSupport {
    private static final String TEST_PATH = "/api/v1/tests/" + TEST_ID;
    private static final String AUTHORIZATION = "Bearer " + ACCESS_TOKEN;
    private static final String UPDATED_TEST = """
            {
                "title": "Новая география",
                "questions": [{"statement": "Столица Италии?", "options": ["Венеция", "Рим"], "correctAnswer": 2}]
            }
            """;

    @Test
    void listsOnlyTestsForTheAuthenticatedAuthor() throws Exception {
        var summary = mock(TestDefinitionRepository.Summary.class);
        when(summary.getId()).thenReturn(TEST_ID);
        when(summary.getTitle()).thenReturn("География");
        when(tests.findByAuthorIdOrderByCreatedAtDescIdDesc(AUTHOR_ID)).thenReturn(List.of(summary));

        mvc.perform(get("/api/v1/tests").header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(TEST_ID.toString()))
                .andExpect(jsonPath("$[0].title").value("География"))
                .andExpect(jsonPath("$[0].questions").doesNotExist());
    }

    @Test
    void authorCanReadQuestionsAndCorrectAnswers() throws Exception {
        TestDefinition test = existingTest();
        when(tests.findByIdAndAuthorId(TEST_ID, AUTHOR_ID)).thenReturn(Optional.of(test));

        mvc.perform(get(TEST_PATH).header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("География"))
                .andExpect(jsonPath("$.inviteCode").value(test.getInviteCode()))
                .andExpect(jsonPath("$.questions[0].statement").value("Столица Франции?"))
                .andExpect(jsonPath("$.questions[0].options[0]").value("Париж"))
                .andExpect(jsonPath("$.questions[0].correctAnswer").value(1));
    }

    @Test
    void updateReplacesContentAndKeepsTheOriginalIdAndAuthor() throws Exception {
        TestDefinition test = existingTest();
        String inviteCode = test.getInviteCode();
        when(tests.findForUpdateByIdAndAuthorId(TEST_ID, AUTHOR_ID)).thenReturn(Optional.of(test));

        mvc.perform(put(TEST_PATH)
                        .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATED_TEST))
                .andExpect(status().isNoContent());

        assertEquals(TEST_ID, test.getId());
        assertEquals(AUTHOR_ID, test.getAuthorId());
        assertEquals(inviteCode, test.getInviteCode());
        assertEquals("Новая география", test.getTitle());
        assertEquals(List.of(new TestDefinition.Question("Столица Италии?", List.of("Венеция", "Рим"), 2)),
                test.getQuestions());
    }

    @Test
    void invalidUpdateKeepsTheExistingTestIntact() throws Exception {
        TestDefinition test = existingTest();
        when(tests.findForUpdateByIdAndAuthorId(TEST_ID, AUTHOR_ID)).thenReturn(Optional.of(test));

        mvc.perform(put(TEST_PATH)
                        .header(HttpHeaders.AUTHORIZATION, AUTHORIZATION)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATED_TEST.replace("\"correctAnswer\": 2", "\"correctAnswer\": 3")))
                .andExpect(status().isBadRequest());

        assertEquals(existingTest().getTitle(), test.getTitle());
        assertEquals(existingTest().getQuestions(), test.getQuestions());
    }

    @Test
    void authorCanDeleteTheirTest() throws Exception {
        when(tests.deleteByIdAndAuthorId(TEST_ID, AUTHOR_ID)).thenReturn(1);

        mvc.perform(delete(TEST_PATH).header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isNoContent());

        verify(tests).deleteByIdAndAuthorId(TEST_ID, AUTHOR_ID);
    }

    @Test
    void authorCanCloseTheirTestMoreThanOnce() throws Exception {
        TestDefinition test = existingTest();
        when(tests.findForUpdateByIdAndAuthorId(TEST_ID, AUTHOR_ID)).thenReturn(Optional.of(test));
        when(tests.findByIdAndAuthorId(TEST_ID, AUTHOR_ID)).thenReturn(Optional.of(test));

        mvc.perform(post(TEST_PATH + "/close").header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isNoContent());
        mvc.perform(post(TEST_PATH + "/close").header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isNoContent());
        mvc.perform(get(TEST_PATH).header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.closed").value(true));

        assertTrue(test.isClosed());
    }

    @Test
    void anotherAuthorCannotCloseTheTest() throws Exception {
        UUID anotherAuthor = UUID.fromString("79741bae-a6bb-45d0-b74c-848a0d8bd231");
        authenticate("other-access-token", anotherAuthor);

        mvc.perform(post(TEST_PATH + "/close").header(HttpHeaders.AUTHORIZATION, "Bearer other-access-token"))
                .andExpect(status().isNotFound());

        verify(tests).findForUpdateByIdAndAuthorId(TEST_ID, anotherAuthor);
    }

    @Test
    void anotherAuthorCannotReadUpdateOrDeleteTheTest() throws Exception {
        UUID anotherAuthor = UUID.fromString("79741bae-a6bb-45d0-b74c-848a0d8bd231");
        authenticate("other-access-token", anotherAuthor);
        String otherAuthorization = "Bearer other-access-token";

        mvc.perform(get("/api/v1/tests").header(HttpHeaders.AUTHORIZATION, otherAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(TEST_PATH).header(HttpHeaders.AUTHORIZATION, otherAuthorization))
                .andExpect(status().isNotFound());
        mvc.perform(put(TEST_PATH).header(HttpHeaders.AUTHORIZATION, otherAuthorization)
                        .contentType(MediaType.APPLICATION_JSON).content(UPDATED_TEST))
                .andExpect(status().isNotFound());
        mvc.perform(delete(TEST_PATH).header(HttpHeaders.AUTHORIZATION, otherAuthorization))
                .andExpect(status().isNotFound());

        verify(tests).findByAuthorIdOrderByCreatedAtDescIdDesc(anotherAuthor);
        verify(tests).findByIdAndAuthorId(TEST_ID, anotherAuthor);
        verify(tests).findForUpdateByIdAndAuthorId(TEST_ID, anotherAuthor);
        verify(tests).deleteByIdAndAuthorId(TEST_ID, anotherAuthor);
    }

    @Test
    void rejectsAnonymousRequests() throws Exception {
        mvc.perform(get("/api/v1/tests")).andExpect(status().isUnauthorized());
        mvc.perform(get(TEST_PATH)).andExpect(status().isUnauthorized());
        mvc.perform(put(TEST_PATH).contentType(MediaType.APPLICATION_JSON).content(UPDATED_TEST))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete(TEST_PATH)).andExpect(status().isUnauthorized());

        verifyNoInteractions(tests);
    }

    private TestDefinition existingTest() {
        var questions = List.of(new TestDefinition.Question("Столица Франции?", List.of("Париж", "Лион"), 1));
        var test = new TestDefinition(AUTHOR_ID, "География", questions);
        ReflectionTestUtils.setField(test, "id", TEST_ID);
        return test;
    }
}
