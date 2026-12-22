package ru.hse.testservice.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;
import ru.hse.testservice.generated.api.McpKeysApi;
import ru.hse.testservice.generated.model.CreateMcpKeyRequest;
import ru.hse.testservice.generated.model.CreatedMcpKey;
import ru.hse.testservice.generated.model.McpKeySummary;
import ru.hse.testservice.service.McpKeyService;

import java.util.List;
import java.util.UUID;

@RestController
public class McpKeyController implements McpKeysApi {
    private final McpKeyService keys;

    McpKeyController(McpKeyService keys) {
        this.keys = keys;
    }

    @Override
    public ResponseEntity<CreatedMcpKey> createMcpKey(CreateMcpKeyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(keys.create(currentOwner(), request.getName()));
    }

    @Override
    public ResponseEntity<List<McpKeySummary>> listMcpKeys() {
        return ResponseEntity.ok(keys.list(currentOwner()));
    }

    @Override
    public ResponseEntity<Void> revokeMcpKey(UUID id) {
        keys.revoke(currentOwner(), id);
        return ResponseEntity.noContent().build();
    }

    private UUID currentOwner() {
        return UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
