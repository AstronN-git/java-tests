package ru.hse.testservice.controller.tests;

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
import org.springframework.test.web.servlet.ResultActions;
import ru.hse.testservice.configuration.SecurityConfig;
import ru.hse.testservice.controller.TestTakingController;
import ru.hse.testservice.entity.TestAttempt;
import ru.hse.testservice.entity.TestDefinition;
import ru.hse.testservice.entity.User;
import ru.hse.testservice.repository.TestAttemptRepository;
import ru.hse.testservice.repository.TestDefinitionRepository;
import ru.hse.testservice.repository.UserRepository;
import ru.hse.testservice.service.TestTakingService;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TestTakingController.class)
@Import({SecurityConfig.class, TestTakingService.class})
class TestTakingHttpTest {
    private static final UUID AUTHOR_ID = UUID.fromString("c02c6cdf-456d-45cd-8d35-fb629819c7ad");
    private static final UUID PARTICIPANT_ID = UUID.fromString("79741bae-a6bb-45d0-b74c-848a0d8bd231");
    private static final UUID TEST_ID = UUID.fromString("3f3bd9be-4b9e-4e8f-a784-42910e527da7");
    private static final UUID ATTEMPT_ID = UUID.fromString("c4579bba-062c-44eb-84d0-6553d8304fd6");
    private static final UUID SUBMISSION_ID = UUID.fromString("590bf3fe-4338-4e6a-836a-6e272544a544");
    private static final String TEST_PATH = "/api/v1/tests/" + TEST_ID;
    private static final String INVITE_CODE = "A1B2C3D4E5F6";
    private static final String INVITE_PATH = "/api/v1/test-invites/" + INVITE_CODE;
    private static final String AUTHOR_TOKEN = "author-access-token";
    private static final String PARTICIPANT_TOKEN = "participant-access-token";

    @Autowired MockMvc mvc;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean TestDefinitionRepository tests;
    @MockitoBean TestAttemptRepository attempts;
    @MockitoBean UserRepository users;

    private final TestDefinition test = new TestDefinition(AUTHOR_ID, "География", List.of(
            new TestDefinition.Question("Столица Италии?", List.of("Венеция", "Рим"), 2),
            new TestDefinition.Question("Столица Франции?", List.of("Париж", "Лион"), 1)
    ));

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(test, "id", TEST_ID);
        ReflectionTestUtils.setField(test, "version", 4L);
        ReflectionTestUtils.setField(test, "inviteCode", INVITE_CODE);
        authenticate(AUTHOR_TOKEN, AUTHOR_ID);
        authenticate(PARTICIPANT_TOKEN, PARTICIPANT_ID);
    }

    @Test
    void bothAuthorAndParticipantCanOpenTheInviteWithoutReceivingCorrectAnswers() throws Exception {
        when(tests.findByInviteCode(INVITE_CODE)).thenReturn(Optional.of(test));

        mvc.perform(get("/api/v1/test-invites/a1b2c3-d4e5f6")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + PARTICIPANT_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("География"))
                .andExpect(jsonPath("$.version").value(4))
                .andExpect(jsonPath("$.questions[0].options[1]").value("Рим"))
                .andExpect(jsonPath("$.questions[0].correctAnswer").doesNotExist());
        mvc.perform(get(INVITE_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + AUTHOR_TOKEN))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsUnknownCodesAndDoesNotUseTheInternalTestIdAsAnInvite() throws Exception {
        mvc.perform(get("/api/v1/test-invites/" + TEST_ID)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + PARTICIPANT_TOKEN))
                .andExpect(status().isNotFound());
        verifyNoInteractions(tests);

        mvc.perform(get(INVITE_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + PARTICIPANT_TOKEN))
                .andExpect(status().isNotFound());
    }

    @Test
    void submissionStoresTheParticipantAndTheirChoicesAndReturnsTheScore() throws Exception {
        User participant = mock(User.class);
        when(tests.findForSubmissionByInviteCode(INVITE_CODE)).thenReturn(Optional.of(test));
        when(users.findById(PARTICIPANT_ID)).thenReturn(Optional.of(participant));
        when(attempts.save(any())).thenAnswer(invocation -> {
            TestAttempt attempt = invocation.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", ATTEMPT_ID);
            return attempt;
        });

        submit(4, "[2,2]").andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ATTEMPT_ID.toString()))
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.totalQuestions").value(2))
                .andExpect(jsonPath("$.answers").doesNotExist());

        var saved = ArgumentCaptor.forClass(TestAttempt.class);
        verify(attempts).save(saved.capture());
        assertSame(participant, saved.getValue().getParticipant());
        assertEquals(List.of(
                new TestAttempt.Answer("Столица Италии?", List.of("Венеция", "Рим"), 2, 2),
                new TestAttempt.Answer("Столица Франции?", List.of("Париж", "Лион"), 1, 2)
        ), saved.getValue().getAnswers());
    }

    @Test
    void retryReturnsTheExistingResultAfterTheTestIsClosed() throws Exception {
        TestAttempt existing = savedAttempt();
        test.close();
        when(tests.findForSubmissionByInviteCode(INVITE_CODE)).thenReturn(Optional.of(test));
        when(attempts.findByTestIdAndParticipantIdAndSubmissionId(TEST_ID, PARTICIPANT_ID, SUBMISSION_ID))
                .thenReturn(Optional.of(existing));

        submit(3, "[2,2]").andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ATTEMPT_ID.toString()))
                .andExpect(jsonPath("$.correctCount").value(1));
        verify(attempts, never()).save(any());
    }

    @Test
    void cannotOpenAClosedTestOrSubmitNewAnswers() throws Exception {
        test.close();
        when(tests.findByInviteCode(INVITE_CODE)).thenReturn(Optional.of(test));
        when(tests.findForSubmissionByInviteCode(INVITE_CODE)).thenReturn(Optional.of(test));

        mvc.perform(get(INVITE_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + PARTICIPANT_TOKEN))
                .andExpect(status().isGone());
        submit(4, "[2,2]").andExpect(status().isGone());
        verify(attempts, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"[2]", "[3,1]", "[null,1]"})
    void rejectsMissingOrOutOfRangeChoices(String choices) throws Exception {
        when(tests.findForSubmissionByInviteCode(INVITE_CODE)).thenReturn(Optional.of(test));

        submit(4, choices).andExpect(status().isBadRequest());
        verify(attempts, never()).save(any());
    }

    @Test
    void rejectsNewSubmissionForAnOldVersion() throws Exception {
        when(tests.findForSubmissionByInviteCode(INVITE_CODE)).thenReturn(Optional.of(test));

        submit(3, "[2,2]").andExpect(status().isConflict());
        verify(attempts, never()).save(any());
    }

    @Test
    void onlyTheAuthorCanReadAttemptSnapshots() throws Exception {
        test.getAttempts().add(savedAttempt());
        test.replaceContent("География обновлена", List.of(
                new TestDefinition.Question("Столица Испании?", List.of("Барселона", "Мадрид"), 2)));
        when(tests.findWithAttemptsByIdAndAuthorId(TEST_ID, AUTHOR_ID)).thenReturn(Optional.of(test));

        mvc.perform(get(TEST_PATH + "/attempts").header(HttpHeaders.AUTHORIZATION, "Bearer " + AUTHOR_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].participantLogin").value("student"))
                .andExpect(jsonPath("$[0].answers[0].statement").value("Столица Италии?"))
                .andExpect(jsonPath("$[0].answers[0].selectedAnswer").value(2));

        mvc.perform(get(TEST_PATH + "/attempts").header(HttpHeaders.AUTHORIZATION, "Bearer " + PARTICIPANT_TOKEN))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsAnonymousRequests() throws Exception {
        mvc.perform(get(INVITE_PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(TEST_PATH + "/attempts")).andExpect(status().isUnauthorized());
        mvc.perform(post(INVITE_PATH + "/attempts").contentType(MediaType.APPLICATION_JSON)
                        .content(submission(4, "[2,2]")))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(tests, attempts, users);
    }

    private ResultActions submit(long version, String answers) throws Exception {
        return mvc.perform(post(INVITE_PATH + "/attempts")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + PARTICIPANT_TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(submission(version, answers)));
    }

    private String submission(long version, String answers) {
        return """
                {"submissionId":"%s","version":%d,"answers":%s}
                """.formatted(SUBMISSION_ID, version, answers);
    }

    private TestAttempt savedAttempt() {
        User participant = mock(User.class);
        when(participant.getLogin()).thenReturn("student");
        var attempt = new TestAttempt(test, participant, SUBMISSION_ID,
                List.of(new TestAttempt.Answer("Столица Италии?", List.of("Венеция", "Рим"), 2, 2)));
        ReflectionTestUtils.setField(attempt, "id", ATTEMPT_ID);
        ReflectionTestUtils.setField(attempt, "createdAt", Instant.parse("2026-12-07T17:00:00Z"));
        return attempt;
    }

    private void authenticate(String token, UUID id) {
        when(jwtDecoder.decode(token)).thenReturn(Jwt.withTokenValue(token)
                .header("alg", "HS256")
                .subject(id.toString())
                .build());
    }
}
