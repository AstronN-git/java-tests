package ru.hse.testservice.tests;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;
import ru.hse.testservice.generated.api.TestsApi;
import ru.hse.testservice.generated.model.CreateTestRequest;
import ru.hse.testservice.generated.model.CreatedTest;

import java.util.UUID;

@RestController
class TestController implements TestsApi {
    private final TestService tests;

    TestController(TestService tests) {
        this.tests = tests;
    }

    @Override
    public ResponseEntity<CreatedTest> createTest(CreateTestRequest request) {
        UUID authorId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        UUID id = tests.create(authorId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new CreatedTest(id));
    }
}
