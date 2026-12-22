package ru.hse.testservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import ru.hse.testservice.entity.McpKey;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface McpKeyRepository extends JpaRepository<McpKey, UUID> {
    List<McpKey> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    @Query("select k.ownerId from McpKey k where k.keyHash = :keyHash")
    Optional<UUID> findOwnerByKeyHash(String keyHash);

    @Modifying
    @Query("delete from McpKey k where k.id = :id and k.ownerId = :ownerId")
    int deleteByIdAndOwnerId(UUID id, UUID ownerId);
}
