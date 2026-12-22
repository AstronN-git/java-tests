package ru.hse.testservice.service;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.hse.testservice.entity.TestDefinition;
import ru.hse.testservice.generated.model.CreateTestRequest;
import ru.hse.testservice.generated.model.TestDetails;
import ru.hse.testservice.generated.model.TestQuestion;
import ru.hse.testservice.generated.model.TestSummary;
import ru.hse.testservice.repository.TestDefinitionRepository;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Service
public class TestService {
    private final TestDefinitionRepository tests;

    TestService(TestDefinitionRepository tests) {
        this.tests = tests;
    }

    public TestDefinition create(UUID authorId, CreateTestRequest request) {
        String title = requiredText(request.getTitle());
        List<TestDefinition.Question> questions = questions(request);
        for (int attempt = 1; ; attempt++) {
            try {
                return tests.saveAndFlush(new TestDefinition(authorId, title, questions));
            } catch (DataIntegrityViolationException exception) {
                if (attempt == 3 || !(exception.getCause() instanceof ConstraintViolationException violation)
                        || !TestDefinition.INVITE_CODE_CONSTRAINT.equals(violation.getConstraintName())) {
                    throw exception;
                }
            }
        }
    }

    public List<TestSummary> list(UUID authorId) {
        return tests.findByAuthorIdOrderByCreatedAtDescIdDesc(authorId).stream()
                .map(test -> new TestSummary(test.getId(), test.getTitle()))
                .toList();
    }

    public TestDetails get(UUID authorId, UUID id) {
        TestDefinition test = tests.findByIdAndAuthorId(id, authorId).orElseThrow(TestService::notFound);
        List<TestQuestion> questions = test.getQuestions().stream()
                .map(question -> new TestQuestion(question.statement(), question.options(), question.correctAnswer()))
                .toList();
        return new TestDetails(test.getId(), test.getTitle(), questions, test.getInviteCode(), test.isClosed());
    }

    @Transactional
    public void update(UUID authorId, UUID id, CreateTestRequest request) {
        TestDefinition test = tests.findForUpdateByIdAndAuthorId(id, authorId).orElseThrow(TestService::notFound);
        test.replaceContent(requiredText(request.getTitle()), questions(request));
    }

    @Transactional
    public void close(UUID authorId, UUID id) {
        tests.findForUpdateByIdAndAuthorId(id, authorId).orElseThrow(TestService::notFound).close();
    }

    @Transactional
    public void delete(UUID authorId, UUID id) {
        if (tests.deleteByIdAndAuthorId(id, authorId) == 0) {
            throw notFound();
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Test not found");
    }

    private static List<TestDefinition.Question> questions(CreateTestRequest request) {
        return request.getQuestions().stream()
                .map(TestService::question)
                .toList();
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
