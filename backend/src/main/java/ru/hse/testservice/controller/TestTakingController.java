package ru.hse.testservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;
import ru.hse.testservice.generated.api.TestTakingApi;
import ru.hse.testservice.generated.model.SubmitTestAttemptRequest;
import ru.hse.testservice.generated.model.TestAttemptDetails;
import ru.hse.testservice.generated.model.TestAttemptResult;
import ru.hse.testservice.generated.model.TestForTaking;
import ru.hse.testservice.service.TestTakingService;

import java.util.List;
import java.util.UUID;

@RestController
public class TestTakingController implements TestTakingApi {
    private final TestTakingService taking;

    TestTakingController(TestTakingService taking) {
        this.taking = taking;
    }

    @Override
    public ResponseEntity<TestForTaking> getTestForTaking(String code) {
        return ResponseEntity.ok(taking.openTest(code));
    }

    @Override
    public ResponseEntity<TestAttemptResult> submitTestAttempt(String code, SubmitTestAttemptRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taking.submit(code, currentUser(), request));
    }

    @Override
    public ResponseEntity<List<TestAttemptDetails>> listTestAttempts(UUID id) {
        return ResponseEntity.ok(taking.listAttempts(id, currentUser()));
    }

    private UUID currentUser() {
        return UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
