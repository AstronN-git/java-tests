package ru.hse.testservice.entity;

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

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tests", uniqueConstraints = @UniqueConstraint(
        name = TestDefinition.INVITE_CODE_CONSTRAINT, columnNames = "invite_code"))
public class TestDefinition extends BaseEntity {
    public static final String INVITE_CODE_CONSTRAINT = "uk_tests_invite_code";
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

    public TestDefinition(UUID authorId, String title, List<Question> questions) {
        this.authorId = authorId;
        byte[] randomCode = new byte[6];
        INVITE_RANDOM.nextBytes(randomCode);
        this.inviteCode = HexFormat.of().withUpperCase().formatHex(randomCode);
        replaceContent(title, questions);
    }

    public void replaceContent(String title, List<Question> questions) {
        this.title = title;
        this.questions = List.copyOf(questions);
    }

    public void close() {
        closed = true;
    }

    public boolean isClosed() {
        return closed;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAuthorId() {
        return authorId;
    }

    public String getTitle() {
        return title;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public long getVersion() {
        return version;
    }

    public List<Question> getQuestions() {
        return questions;
    }

    public List<TestAttempt> getAttempts() {
        return attempts;
    }

    public record Question(String statement, List<String> options, int correctAnswer) {
    }
}
