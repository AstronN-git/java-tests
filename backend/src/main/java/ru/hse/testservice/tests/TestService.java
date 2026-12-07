package ru.hse.testservice.tests;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.hse.testservice.generated.model.CreateTestRequest;
import ru.hse.testservice.generated.model.TestQuestion;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Service
class TestService {
    private final TestDefinitionRepository tests;

    TestService(TestDefinitionRepository tests) {
        this.tests = tests;
    }

    UUID create(UUID authorId, CreateTestRequest request) {
        String title = requiredText(request.getTitle());
        List<TestDefinition.Question> questions = request.getQuestions().stream()
                .map(TestService::question)
                .toList();
        return tests.save(new TestDefinition(authorId, title, questions)).getId();
    }

    private static TestDefinition.Question question(TestQuestion question) {
        if (question == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing question");
        }

        String statement = requiredText(question.getStatement());
        List<String> options = question.getOptions().stream().map(TestService::requiredText).toList();
        int correctAnswer = question.getCorrectAnswer();
        if (correctAnswer < 1 || correctAnswer > options.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Correct answer is outside the options");
        }
        return new TestDefinition.Question(statement, options, correctAnswer);
    }

    private static String requiredText(String value) {
        if (value == null || value.isBlank() || value.indexOf('\0') >= 0
                || !StandardCharsets.UTF_8.newEncoder().canEncode(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected non-empty text");
        }
        return value.strip();
    }
}
