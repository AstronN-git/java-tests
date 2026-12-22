package ru.hse.testservice.service;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.hse.testservice.entity.McpKey;
import ru.hse.testservice.generated.model.CreatedMcpKey;
import ru.hse.testservice.generated.model.McpKeySummary;
import ru.hse.testservice.repository.McpKeyRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class McpKeyService {
    private static final String PREFIX = "mcp_";
    private final SecureRandom random = new SecureRandom();
    private final McpKeyRepository keys;

    McpKeyService(McpKeyRepository keys) {
        this.keys = keys;
    }

    public CreatedMcpKey create(UUID ownerId, String name) {
        if (name.isBlank() || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid key name");
        }
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        String key = PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        try {
            McpKey saved = keys.saveAndFlush(new McpKey(ownerId, name.strip(), hash(key)));
            return new CreatedMcpKey(saved.getId(), key);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "uk_mcp_keys_owner_name".equals(violation.getConstraintName())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Key name is already taken");
            }
            throw exception;
        }
    }

    public List<McpKeySummary> list(UUID ownerId) {
        return keys.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(key -> new McpKeySummary(key.getId(), key.getName(), key.getCreatedAt().atOffset(ZoneOffset.UTC)))
                .toList();
    }

    @Transactional
    public void revoke(UUID ownerId, UUID id) {
        if (keys.deleteByIdAndOwnerId(id, ownerId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Key not found");
        }
    }

    public Optional<UUID> findOwner(String key) {
        if (!key.startsWith(PREFIX)) {
            return Optional.empty();
        }
        return keys.findOwnerByKeyHash(hash(key));
    }

    private static String hash(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
