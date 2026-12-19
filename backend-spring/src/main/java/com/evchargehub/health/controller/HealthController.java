package com.evchargehub.health.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reports that the application process is running and able to handle
 * requests. This is an APPLICATION health check only — it does not open
 * a database connection or verify MySQL connectivity. A true database
 * health check is a separate, not-yet-implemented concern.
 */
@RestController
public class HealthController {

    @GetMapping("/api/v1/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("application", "EV ChargeHub");
        return ResponseEntity.ok(body);
    }
}