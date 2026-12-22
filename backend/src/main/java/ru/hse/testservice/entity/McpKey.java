package ru.hse.testservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "mcp_keys")
public class McpKey extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(name = "key_hash", nullable = false, updatable = false, length = 64)
    private String keyHash;

    protected McpKey() {
    }

    public McpKey(UUID ownerId, String name, String keyHash) {
        this.ownerId = ownerId;
        this.name = name;
        this.keyHash = keyHash;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
