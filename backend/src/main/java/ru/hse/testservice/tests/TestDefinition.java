package ru.hse.testservice.tests;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.hse.testservice.persistence.TimestampedEntity;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tests", uniqueConstraints = @UniqueConstraint(
        name = TestDefinition.INVITE_CODE_CONSTRAINT, columnNames = "invite_code"))
class TestDefinition extends TimestampedEntity {
    static final String INVITE_CODE_CONSTRAINT = "uk_tests_invite_code";
    private static final SecureRandom INVITE_RANDOM = new SecureRandom();

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "author_id", nullable = false, updatable = false)
    private UUID authorId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "invite_code", nullable = false, updatable = false, length = 12)
    private String inviteCode;

    @Column(nullable = false)
    private boolean closed;

    @Version
    @Column(nullable = false)
    private long version;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<Question> questions;

    @OneToMany(mappedBy = "test")
    @OrderBy("createdAt DESC, id DESC")
    private List<TestAttempt> attempts = new ArrayList<>();

    protected TestDefinition() {
    }

    TestDefinition(UUID authorId, String title, List<Question> questions) {
        this.authorId = authorId;
        byte[] randomCode = new byte[6];
        INVITE_RANDOM.nextBytes(randomCode);
        this.inviteCode = HexFormat.of().withUpperCase().formatHex(randomCode);
        replaceContent(title, questions);
    }

    void replaceContent(String title, List<Question> questions) {
        this.title = title;
        this.questions = List.copyOf(questions);
    }

    void close() {
        closed = true;
    }

    boolean isClosed() {
        return closed;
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

    String getInviteCode() {
        return inviteCode;
    }

    long getVersion() {
        return version;
    }

    List<Question> getQuestions() {
        return questions;
    }

    List<TestAttempt> getAttempts() {
        return attempts;
    }

    record Question(String statement, List<String> options, int correctAnswer) {
    }
}
