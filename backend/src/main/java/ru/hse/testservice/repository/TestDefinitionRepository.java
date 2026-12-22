package ru.hse.testservice.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.hse.testservice.entity.TestDefinition;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TestDefinitionRepository extends JpaRepository<TestDefinition, UUID> {
    List<Summary> findByAuthorIdOrderByCreatedAtDescIdDesc(UUID authorId);

    Optional<TestDefinition> findByInviteCode(String inviteCode);

    Optional<TestDefinition> findByIdAndAuthorId(UUID id, UUID authorId);

    @EntityGraph(attributePaths = {"attempts", "attempts.participant"})
    Optional<TestDefinition> findWithAttemptsByIdAndAuthorId(UUID id, UUID authorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TestDefinition> findForSubmissionByInviteCode(String inviteCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TestDefinition> findForUpdateByIdAndAuthorId(UUID id, UUID authorId);

    @Modifying
    @Query("delete from TestDefinition t where t.id = :id and t.authorId = :authorId")
    int deleteByIdAndAuthorId(@Param("id") UUID id, @Param("authorId") UUID authorId);

    interface Summary {
        UUID getId();

        String getTitle();
    }
}
