package ru.hse.testservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.hse.testservice.entity.TestAttempt;

import java.util.Optional;
import java.util.UUID;

public interface TestAttemptRepository extends JpaRepository<TestAttempt, UUID> {
    Optional<TestAttempt> findByTestIdAndParticipantIdAndSubmissionId(UUID testId, UUID participantId, UUID submissionId);
}
