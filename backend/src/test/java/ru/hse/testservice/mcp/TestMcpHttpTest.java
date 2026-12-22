package ru.hse.testservice.mcp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import ru.hse.testservice.entity.TestDefinition;
import ru.hse.testservice.repository.McpKeyRepository;
import ru.hse.testservice.repository.TestAttemptRepository;
import ru.hse.testservice.repository.TestDefinitionRepository;
import ru.hse.testservice.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration")
@AutoConfigureMockMvc
class TestMcpHttpTest {
    private static final UUID AUTHOR_ID = UUID.fromString("c02c6cdf-456d-45cd-8d35-fb629819c7ad");
    private static final UUID TEST_ID = UUID.fromString("3f3bd9be-4b9e-4e8f-a784-42910e527da7");
    private static final String MCP_KEY = "mcp_test_key";
    private static final String CREATE_TEST = """
            {"jsonrpc":"2.0","id":1,"method":"tools/call","params":{
              "name":"create_test",
              "arguments":{"title":"География","questions":[
                {"statement":"Столица Италии?","options":["Венеция","Рим"],"correctAnswer":%d}
              ]}
            }}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean McpKeyRepository keys;
    @MockitoBean JdbcClient jdbc;
    @MockitoBean UserRepository users;
    @MockitoBean TestDefinitionRepository tests;
    @MockitoBean TestAttemptRepository attempts;

    @BeforeEach
    void authenticateAuthor() {
        when(keys.findOwnerByKeyHash(anyString())).thenReturn(Optional.of(AUTHOR_ID));
    }

    @Test
    void listsCreateTestWithOnlyTheTitleAndQuestionsAsArguments() throws Exception {
        mvc.perform(mcpRequest("""
                        {"jsonrpc":"2.0","id":1,"method":"initialize","params":{
                          "protocolVersion":"2025-11-25","capabilities":{},
                          "clientInfo":{"name":"mcp-http-test","version":"1.0"}
                        }}
                        """).header(HttpHeaders.AUTHORIZATION, "Bearer " + MCP_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.protocolVersion").value("2025-11-25"))
                .andExpect(jsonPath("$.result.serverInfo.name").value("test-service"));

        mvc.perform(mcpRequest("""
                        {"jsonrpc":"2.0","id":1,"method":"tools/list"}
                        """).header(HttpHeaders.AUTHORIZATION, "Bearer " + MCP_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.tools.length()").value(1))
                .andExpect(jsonPath("$.result.tools[0].name").value("create_test"))
                .andExpect(jsonPath("$.result.tools[0].inputSchema.properties.length()").value(2))
                .andExpect(jsonPath("$.result.tools[0].inputSchema.properties.title.type").value("string"))
                .andExpect(jsonPath("$.result.tools[0].inputSchema.properties.questions.type").value("array"));
    }

    @Test
    void savesQuestionsForTheAuthenticatedAuthorAndReturnsTheInvite() throws Exception {
        when(tests.saveAndFlush(any())).thenAnswer(invocation -> {
            TestDefinition test = invocation.getArgument(0);
            ReflectionTestUtils.setField(test, "id", TEST_ID);
            ReflectionTestUtils.setField(test, "inviteCode", "ABCDEF123456");
            return test;
        });

        mvc.perform(mcpRequest(CREATE_TEST.formatted(2))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + MCP_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(false))
                .andExpect(jsonPath("$.result.structuredContent.id").value(TEST_ID.toString()))
                .andExpect(jsonPath("$.result.structuredContent.inviteCode").value("ABCDEF123456"))
                .andExpect(jsonPath("$.result.structuredContent.invitePath").value("/tests/take/ABCDEF123456"));

        var saved = ArgumentCaptor.forClass(TestDefinition.class);
        verify(tests).saveAndFlush(saved.capture());
        assertEquals(AUTHOR_ID, saved.getValue().getAuthorId());
        assertEquals("География", saved.getValue().getTitle());
        assertEquals(List.of(new TestDefinition.Question("Столица Италии?", List.of("Венеция", "Рим"), 2)),
                saved.getValue().getQuestions());
    }

    @Test
    void rejectsAnAnswerOutsideTheOptionsWithoutSaving() throws Exception {
        mvc.perform(mcpRequest(CREATE_TEST.formatted(3))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + MCP_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(true))
                .andExpect(jsonPath("$.result.content[0].text").value("Correct answer is outside the options"));

        verifyNoInteractions(tests);
    }

    @Test
    void appliesTheSameQuestionValidationAsTheRestApi() throws Exception {
        mvc.perform(mcpRequest(CREATE_TEST.formatted(1).replace("\"Венеция\",\"Рим\"", "\"Рим\""))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + MCP_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(true));

        verifyNoInteractions(tests);
    }

    @Test
    void rejectsRequestsWithoutKey() throws Exception {
        mvc.perform(mcpRequest(CREATE_TEST.formatted(2))).andExpect(status().isUnauthorized());
        verifyNoInteractions(tests);
    }

    @Test
    void rejectsRequestsFromAnUntrustedOrigin() throws Exception {
        mvc.perform(mcpRequest(CREATE_TEST.formatted(2))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + MCP_KEY)
                        .header(HttpHeaders.ORIGIN, "https://example.com"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(tests);
    }

    private MockHttpServletRequestBuilder mcpRequest(String body) {
        return post("/mcp")
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .contentType(MediaType.APPLICATION_JSON)
                .header("MCP-Protocol-Version", "2025-11-25")
                .content(body);
    }
}
