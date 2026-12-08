package ru.hse.testservice.tests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class TestLifecycleIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void authorCreatesTestParticipantCompletesItAndClosingStopsNewAttempts() throws Exception {
        String author = registerAndLogin("author");
        String participant = registerAndLogin("student");
        String id = response(mvc.perform(authenticatedPost("/api/v1/tests", author, Map.of(
                        "title", "География",
                        "questions", List.of(Map.of(
                                "statement", "Столица Италии?",
                                "options", List.of("Рим", "Венеция"),
                                "correctAnswer", 1)))))
                .andExpect(status().isCreated()).andReturn()).get("id").asText();
        String testPath = "/api/v1/tests/" + id;
        String inviteCode = response(mvc.perform(authenticatedGet(testPath, author))
                .andExpect(status().isOk()).andExpect(jsonPath("$.closed").value(false)).andReturn())
                .get("inviteCode").asText();
        String invitePath = "/api/v1/test-invites/" + inviteCode;
        long version = response(mvc.perform(authenticatedGet(invitePath, participant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].options[0]").value("Рим"))
                .andExpect(jsonPath("$.questions[0].correctAnswer").doesNotExist()).andReturn())
                .get("version").asLong();

        String attemptsPath = invitePath + "/attempts";
        Map<String, Object> submission = submission(version);
        String attemptId = response(mvc.perform(authenticatedPost(attemptsPath, participant, submission))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correctCount").value(1)).andReturn()).get("id").asText();
        mvc.perform(authenticatedGet(testPath + "/attempts", participant)).andExpect(status().isNotFound());

        mvc.perform(post(testPath + "/close").header(HttpHeaders.AUTHORIZATION, "Bearer " + participant))
                .andExpect(status().isNotFound());
        mvc.perform(post(testPath + "/close").header(HttpHeaders.AUTHORIZATION, "Bearer " + author))
                .andExpect(status().isNoContent());
        mvc.perform(authenticatedGet(testPath, author))
                .andExpect(status().isOk()).andExpect(jsonPath("$.closed").value(true));
        mvc.perform(authenticatedGet(invitePath, participant)).andExpect(status().isGone());
        mvc.perform(authenticatedPost(attemptsPath, participant, submission(version))).andExpect(status().isGone());
        mvc.perform(authenticatedPost(attemptsPath, participant, submission))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(attemptId));

        mvc.perform(authenticatedGet(testPath + "/attempts", author))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].participantLogin").value("student"))
                .andExpect(jsonPath("$[0].submittedAt").isString())
                .andExpect(jsonPath("$[0].answers[0].selectedAnswer").value(1));
    }

    private String registerAndLogin(String login) throws Exception {
        byte[] credentials = json.writeValueAsBytes(Map.of("login", login, "password", "example-password"));
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(status().isCreated());
        return response(mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(status().isOk()).andReturn()).get("accessToken").asText();
    }

    private MockHttpServletRequestBuilder authenticatedGet(String path, String token) {
        return get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private MockHttpServletRequestBuilder authenticatedPost(String path, String token, Object body) throws Exception {
        return post(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
    }

    private Map<String, Object> submission(long version) {
        return Map.of("submissionId", UUID.randomUUID(), "version", version, "answers", List.of(1));
    }

    private JsonNode response(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsByteArray());
    }
}
