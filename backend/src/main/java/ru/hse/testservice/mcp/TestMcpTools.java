package ru.hse.testservice.mcp;

import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import jakarta.validation.Validator;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import ru.hse.testservice.configuration.TestMcpConfiguration;
import ru.hse.testservice.entity.TestDefinition;
import ru.hse.testservice.generated.model.CreateTestRequest;
import ru.hse.testservice.generated.model.TestQuestion;
import ru.hse.testservice.service.TestService;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class TestMcpTools {
    private final TestService tests;
    private final Validator validator;

    TestMcpTools(TestService tests, Validator validator) {
        this.tests = tests;
        this.validator = validator;
    }

    @McpTool(name = "create_test",
            description = "Save a multiple-choice test for the signed-in user and return its invitation.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    public CallToolResult createTest(
            McpTransportContext context,
            @McpToolParam(description = "Test title, up to 200 characters", required = true) String title,
            @McpToolParam(description = "At least one question. Each question needs a statement, at least two options "
                    + "and the one-based index of the correct option in correctAnswer.", required = true)
            List<TestQuestion> questions) {
        if (!(context.get(TestMcpConfiguration.AUTHOR_ID) instanceof String authorId)) {
            return error("A signed-in user is required.");
        }

        var request = new CreateTestRequest(title, questions);
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            return error(violations.stream()
                    .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                    .sorted()
                    .collect(Collectors.joining(", ")));
        }

        TestDefinition test;
        try {
            test = tests.create(UUID.fromString(authorId), request);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() == HttpStatus.BAD_REQUEST) {
                return error(exception.getReason());
            }
            throw exception;
        }

        String invitePath = "/tests/take/" + test.getInviteCode();
        return CallToolResult.builder()
                .structuredContent(Map.of("id", test.getId().toString(),
                        "inviteCode", test.getInviteCode(), "invitePath", invitePath))
                .addTextContent("Created test %s. Invitation code %s. Open %s on the site."
                        .formatted(test.getId(), test.getInviteCode(), invitePath))
                .build();
    }

    private static CallToolResult error(String message) {
        return CallToolResult.builder().isError(true).addTextContent(message).build();
    }
}
