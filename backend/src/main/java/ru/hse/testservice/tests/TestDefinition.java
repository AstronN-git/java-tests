package ru.hse.testservice.tests;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.hse.testservice.persistence.TimestampedEntity;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tests")
class TestDefinition extends TimestampedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "author_id", nullable = false, updatable = false)
    private UUID authorId;

    @Column(nullable = false, length = 200)
    private String title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<Question> questions;

    protected TestDefinition() {
    }

    TestDefinition(UUID authorId, String title, List<Question> questions) {
        this.authorId = authorId;
        replaceContent(title, questions);
    }

    void replaceContent(String title, List<Question> questions) {
        this.title = title;
        this.questions = List.copyOf(questions);
    }

    UUID getId() {
        return id;
    }

    UUID getAuthorId() {
        return authorId;
    }

    String getTitle() {
        return title;
    }

    List<Question> getQuestions() {
        return questions;
    }

    record Question(String statement, List<String> options, int correctAnswer) {
    }
}
