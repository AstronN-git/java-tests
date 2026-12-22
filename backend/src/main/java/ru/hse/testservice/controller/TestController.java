package ru.hse.testservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;
import ru.hse.testservice.generated.api.TestsApi;
import ru.hse.testservice.generated.model.CreateTestRequest;
import ru.hse.testservice.generated.model.CreatedTest;
import ru.hse.testservice.generated.model.TestDetails;
import ru.hse.testservice.generated.model.TestSummary;
import ru.hse.testservice.service.TestService;

import java.util.List;
import java.util.UUID;

@RestController
public class TestController implements TestsApi {
    private final TestService tests;

    TestController(TestService tests) {
        this.tests = tests;
    }

    @Override
    public ResponseEntity<CreatedTest> createTest(CreateTestRequest request) {
        UUID id = tests.create(currentAuthor(), request).getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(new CreatedTest(id));
    }

    @Override
    public ResponseEntity<List<TestSummary>> listTests() {
        return ResponseEntity.ok(tests.list(currentAuthor()));
    }

    @Override
    public ResponseEntity<TestDetails> getTest(UUID id) {
        return ResponseEntity.ok(tests.get(currentAuthor(), id));
    }

    @Override
    public ResponseEntity<Void> updateTest(UUID id, CreateTestRequest request) {
        tests.update(currentAuthor(), id, request);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> closeTest(UUID id) {
        tests.close(currentAuthor(), id);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> deleteTest(UUID id) {
        tests.delete(currentAuthor(), id);
        return ResponseEntity.noContent().build();
    }

    private UUID currentAuthor() {
        return UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
