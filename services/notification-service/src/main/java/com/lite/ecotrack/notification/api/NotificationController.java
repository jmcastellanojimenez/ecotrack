package com.lite.ecotrack.notification.api;

import com.lite.ecotrack.notification.domain.Notification;
import com.lite.ecotrack.notification.repo.InMemoryNotificationRepo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notification API", description = "Multi-channel messaging")
public class NotificationController {

    private final InMemoryNotificationRepo repo;

    public NotificationController(InMemoryNotificationRepo repo) {
        this.repo = repo;
    }

    @GetMapping("/ping")
    @Operation(summary = "Ping endpoint")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of("service","notification-service","status","ok"));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get user notifications")
    public ResponseEntity<List<Notification>> getUserNotifications(@PathVariable Long userId) {
        return ResponseEntity.ok(repo.findByUserId(userId));
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Mark notification as read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long id) {
        return repo.findById(id).map(n -> { n.setRead(true); repo.save(n); return ResponseEntity.ok().<Void>build(); })
                .orElse(ResponseEntity.notFound().build());
    }
}
