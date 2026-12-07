package ru.hse.testservice.tests;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;
import ru.hse.testservice.auth.User;
import ru.hse.testservice.persistence.TimestampedEntity;

import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "test_attempts",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_attempt_submission", columnNames = {"test_id", "participant_id", "submission_id"})
)
class TestAttempt extends TimestampedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private TestDefinition test;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false, updatable = false)
    private User participant;

    @Column(name = "submission_id", nullable = false, updatable = false)
    private UUID submissionId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private List<Answer> answers;

    @Column(name = "correct_count", nullable = false, updatable = false)
    private int correctCount;

    protected TestAttempt() {
    }

    TestAttempt(TestDefinition test, User participant, UUID submissionId, List<Answer> answers) {
        this.test = test;
        this.participant = participant;
        this.submissionId = submissionId;
        this.answers = List.copyOf(answers);
        this.correctCount = (int) answers.stream()
                .filter(answer -> answer.selectedAnswer() == answer.correctAnswer())
                .count();
    }

    UUID getId() {
        return id;
    }

    User getParticipant() {
        return participant;
    }

    List<Answer> getAnswers() {
        return answers;
    }

    int getCorrectCount() {
        return correctCount;
    }

    record Answer(String statement, List<String> options, int correctAnswer, int selectedAnswer) {
    }
}
