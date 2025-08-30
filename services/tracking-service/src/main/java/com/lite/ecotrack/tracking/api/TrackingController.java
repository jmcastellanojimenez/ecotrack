package com.lite.ecotrack.tracking.api;

import com.lite.ecotrack.tracking.api.dto.ActivityDto;
import com.lite.ecotrack.tracking.api.dto.ActivityStatsDto;
import com.lite.ecotrack.tracking.api.dto.CreateActivityRequest;
import com.lite.ecotrack.tracking.domain.Activity;
import com.lite.ecotrack.tracking.repo.ActivityRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/activities", "/api/tracking"})
@Tag(name = "Tracking API", description = "Activity ingestion and event publishing")
public class TrackingController {

    private final ActivityRepository activities;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Counter activityIngestions;

    public TrackingController(ActivityRepository activities, KafkaTemplate<String, Object> kafkaTemplate, MeterRegistry registry) {
        this.activities = activities;
        this.kafkaTemplate = kafkaTemplate;
        this.activityIngestions = Counter.builder("ecotrack_activity_ingestion_total")
                .description("Total ingested activities")
                .register(registry);
    }

    @GetMapping("/ping")
    @Operation(summary = "Ping endpoint", description = "Verifies service is reachable")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of("service","tracking-service","status","ok"));
    }

    @PostMapping
    @Operation(summary = "Ingest activity", description = "Accepts an activity, stores it, and publishes Kafka event")
    public ResponseEntity<ActivityDto> ingest(@RequestBody @Valid CreateActivityRequest request) {
        Activity a = new Activity();
        a.setUserId(request.userId());
        a.setActivityType(request.activityType());
        a.setCarbonFootprint(request.carbonFootprint());
        Activity saved = activities.save(a);
        Map<String,Object> event = Map.of(
                "type","user.activity.created",
                "activityId", saved.getId(),
                "userId", saved.getUserId(),
                "activityType", saved.getActivityType(),
                "carbonFootprint", saved.getCarbonFootprint()
        );
        kafkaTemplate.send("user.activity.created", String.valueOf(saved.getUserId()), event);
        activityIngestions.increment();
        return ResponseEntity.ok(new ActivityDto(saved.getId(), saved.getUserId(), saved.getActivityType(), saved.getCarbonFootprint(), saved.getTimestamp()));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get activities for user")
    public ResponseEntity<List<ActivityDto>> getUserActivities(@PathVariable Long userId) {
        List<ActivityDto> list = activities.findByUserId(userId)
                .stream().map(a -> new ActivityDto(a.getId(), a.getUserId(), a.getActivityType(), a.getCarbonFootprint(), a.getTimestamp()))
                .toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/stats/{userId}")
    @Operation(summary = "Get activity stats for user", description = "Returns count and carbon footprint aggregates for a user")
    public ResponseEntity<ActivityStatsDto> getUserStats(@PathVariable Long userId) {
        List<Activity> list = activities.findByUserId(userId);
        long count = list.size();
        double total = list.stream().mapToDouble(Activity::getCarbonFootprint).sum();
        double avg = count == 0 ? 0.0 : total / count;
        return ResponseEntity.ok(new ActivityStatsDto(userId, count, total, avg));
    }
}
