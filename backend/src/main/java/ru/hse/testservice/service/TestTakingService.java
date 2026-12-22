package ru.hse.testservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.hse.testservice.entity.TestAttempt;
import ru.hse.testservice.entity.TestDefinition;
import ru.hse.testservice.entity.User;
import ru.hse.testservice.generated.model.QuestionForTaking;
import ru.hse.testservice.generated.model.SubmitTestAttemptRequest;
import ru.hse.testservice.generated.model.TestAttemptAnswer;
import ru.hse.testservice.generated.model.TestAttemptDetails;
import ru.hse.testservice.generated.model.TestAttemptResult;
import ru.hse.testservice.generated.model.TestForTaking;
import ru.hse.testservice.repository.TestAttemptRepository;
import ru.hse.testservice.repository.TestDefinitionRepository;
import ru.hse.testservice.repository.UserRepository;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class TestTakingService {
    private static final Pattern INVITE_CODE = Pattern.compile("[0-9A-Fa-f]{6}-?[0-9A-Fa-f]{6}");

    private final TestDefinitionRepository tests;
    private final TestAttemptRepository attempts;
    private final UserRepository users;

    TestTakingService(TestDefinitionRepository tests, TestAttemptRepository attempts, UserRepository users) {
        this.tests = tests;
        this.attempts = attempts;
        this.users = users;
    }

    public TestForTaking openTest(String code) {
        TestDefinition test = tests.findByInviteCode(normalizeCode(code)).orElseThrow(TestTakingService::notFound);
        requireOpen(test);
        List<QuestionForTaking> questions = test.getQuestions().stream()
                .map(question -> new QuestionForTaking(question.statement(), question.options()))
                .toList();
        return new TestForTaking(test.getTitle(), test.getVersion(), questions);
    }

    @Transactional
    public TestAttemptResult submit(String code, UUID participantId, SubmitTestAttemptRequest request) {
        TestDefinition test = tests.findForSubmissionByInviteCode(normalizeCode(code))
                .orElseThrow(TestTakingService::notFound);
        var existing = attempts.findByTestIdAndParticipantIdAndSubmissionId(
                test.getId(), participantId, request.getSubmissionId());
        if (existing.isPresent()) {
            return result(existing.get());
        }

        requireOpen(test);
        if (test.getVersion() != request.getVersion()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Test changed after it was opened");
        }

        var answers = grade(test.getQuestions(), request.getAnswers());
        User participant = users.findById(participantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return result(attempts.save(new TestAttempt(test, participant, request.getSubmissionId(), answers)));
    }

    @Transactional(readOnly = true)
    public List<TestAttemptDetails> listAttempts(UUID id, UUID authorId) {
        TestDefinition test = tests.findWithAttemptsByIdAndAuthorId(id, authorId)
                .orElseThrow(TestTakingService::notFound);
        return test.getAttempts().stream().map(TestTakingService::details).toList();
    }

    private static List<TestAttempt.Answer> grade(List<TestDefinition.Question> questions, List<Integer> choices) {
        if (choices.size() != questions.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected one choice for each question");
        }

        List<TestAttempt.Answer> answers = new ArrayList<>(questions.size());
        for (int index = 0; index < questions.size(); index++) {
            TestDefinition.Question question = questions.get(index);
            Integer choice = choices.get(index);
            if (choice == null || choice < 1 || choice > question.options().size()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choice is outside the options");
            }
            answers.add(new TestAttempt.Answer(
                    question.statement(), List.copyOf(question.options()), question.correctAnswer(), choice));
        }
        return answers;
    }

    private static TestAttemptResult result(TestAttempt attempt) {
        return new TestAttemptResult(attempt.getId(), attempt.getCorrectCount(), attempt.getAnswers().size());
    }

    private static TestAttemptDetails details(TestAttempt attempt) {
        List<TestAttemptAnswer> answers = attempt.getAnswers().stream()
                .map(answer -> new TestAttemptAnswer(
                        answer.statement(), answer.options(), answer.correctAnswer(), answer.selectedAnswer()))
                .toList();
        return new TestAttemptDetails(attempt.getId(), attempt.getParticipant().getLogin(),
                attempt.getCreatedAt().atOffset(ZoneOffset.UTC), attempt.getCorrectCount(), answers);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Test not found");
    }

    private static void requireOpen(TestDefinition test) {
        if (test.isClosed()) {
            throw new ResponseStatusException(HttpStatus.GONE, "Test is closed");
        }
    }

    private static String normalizeCode(String code) {
        if (!INVITE_CODE.matcher(code).matches()) {
            throw notFound();
        }
        return code.replace("-", "").toUpperCase(Locale.ROOT);
    }
}
