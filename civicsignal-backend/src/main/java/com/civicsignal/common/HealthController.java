package com.civicsignal.common;

import com.civicsignal.common.response.HealthResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Exposes a lightweight readiness/health endpoint to verify the backend is running.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final String applicationName;

    public HealthController(
            @Value("${spring.application.name:civicsignal-backend}") String applicationName
    ) {
        this.applicationName = applicationName;
    }

    @GetMapping
    public ResponseEntity<HealthResponse> checkHealth() {
        HealthResponse response = new HealthResponse(
                "UP",
                applicationName,
                "CIVICSIGNAL backend is running",
                Instant.now()
        );
        return ResponseEntity.ok(response);
    }
}
