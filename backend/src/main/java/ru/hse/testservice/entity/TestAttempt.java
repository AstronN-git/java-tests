package ru.hse.testservice.entity;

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

import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "test_attempts",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_attempt_submission", columnNames = {"test_id", "participant_id", "submission_id"})
)
public class TestAttempt extends BaseEntity {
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

    public TestAttempt(TestDefinition test, User participant, UUID submissionId, List<Answer> answers) {
        this.test = test;
        this.participant = participant;
        this.submissionId = submissionId;
        this.answers = List.copyOf(answers);
        this.correctCount = (int) answers.stream()
                .filter(answer -> answer.selectedAnswer() == answer.correctAnswer())
                .count();
    }

    public UUID getId() {
        return id;
    }

    public User getParticipant() {
        return participant;
    }

    public List<Answer> getAnswers() {
        return answers;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public record Answer(String statement, List<String> options, int correctAnswer, int selectedAnswer) {
    }
}
