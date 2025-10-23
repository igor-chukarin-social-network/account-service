package ru.skillbox.socialnetwork.account.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.skillbox.socialnetwork.account.repository.AccountRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
@Slf4j
public class HealthController {

    private final AccountRepository accountRepository;

    @GetMapping
    public ResponseEntity<Map<String, Object>> healthCheck() {
        log.debug("🔍 Health check requested");

        Map<String, Object> healthInfo = new HashMap<>();
        healthInfo.put("status", "UP");
        healthInfo.put("timestamp", LocalDateTime.now());
        healthInfo.put("service", "Account Service");

        try {
            // Проверяем доступность БД
            long accountCount = accountRepository.count();
            healthInfo.put("database", "CONNECTED");
            healthInfo.put("accountsInDatabase", accountCount);
        } catch (Exception e) {
            log.error("❌ Database health check failed", e);
            healthInfo.put("database", "DISCONNECTED");
            healthInfo.put("error", e.getMessage());
        }

        return ResponseEntity.ok(healthInfo);
    }

    @GetMapping("/readiness")
    public ResponseEntity<Map<String, Object>> readinessCheck() {
        Map<String, Object> readinessInfo = new HashMap<>();
        readinessInfo.put("status", "READY");
        readinessInfo.put("timestamp", LocalDateTime.now());

        // Здесь можно добавить дополнительные проверки готовности
        // Например, проверка подключения к Kafka, Redis и т.д.

        return ResponseEntity.ok(readinessInfo);
    }

    @GetMapping("/liveness")
    public ResponseEntity<Map<String, Object>> livenessCheck() {
        Map<String, Object> livenessInfo = new HashMap<>();
        livenessInfo.put("status", "ALIVE");
        livenessInfo.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(livenessInfo);
    }
}
