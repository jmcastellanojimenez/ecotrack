package com.lite.ecotrack.analytics.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics API", description = "Report generation and calculations")
public class AnalyticsController {

    @GetMapping("/ping")
    @Operation(summary = "Ping endpoint")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of("service","analytics-service","status","ok"));
    }

    @PostMapping("/report")
    @Operation(summary = "Generate report", description = "Simulates S3 store and returns URL")
    public ResponseEntity<Map<String, Object>> genReport(@RequestBody Map<String,Object> request) {
        return ResponseEntity.ok(Map.of(
                "reportId", "r-" + System.currentTimeMillis(),
                "s3Url", "https://cdn.example.com/reports/demo.pdf",
                "cached", true
        ));
    }
}
