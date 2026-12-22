package ru.hse.testservice.controller;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.RestController;
import ru.hse.testservice.generated.api.StatusApi;
import ru.hse.testservice.generated.model.ServiceStatus;

@RestController
public class StatusController implements StatusApi {
    private final JdbcClient jdbc;

    StatusController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ResponseEntity<ServiceStatus> getStatus() {
        try {
            jdbc.sql("SELECT 1").query(Integer.class).single();
            return ResponseEntity.ok(new ServiceStatus(ServiceStatus.DatabaseEnum.UP));
        } catch (DataAccessException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ServiceStatus(ServiceStatus.DatabaseEnum.DOWN));
        }
    }
}
