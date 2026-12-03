package com.studyy.flashcard.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Health check cho smoke test va systemd.
 *
 * <p>Study service chi nghe loopback nen endpoint nay khong lo ra internet.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {

        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "service", "flashcard",
                "time", Instant.now().toString()
        ));
    }
}
