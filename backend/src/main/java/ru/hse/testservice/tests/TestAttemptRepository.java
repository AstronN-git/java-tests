package ru.hse.testservice.tests;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface TestAttemptRepository extends JpaRepository<TestAttempt, UUID> {
    Optional<TestAttempt> findByTestIdAndParticipantIdAndSubmissionId(UUID testId, UUID participantId, UUID submissionId);
}
