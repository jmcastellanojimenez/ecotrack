package com.lite.ecotrack.notification.kafka;

import com.lite.ecotrack.notification.domain.Notification;
import com.lite.ecotrack.notification.repo.InMemoryNotificationRepo;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ActivityEventListener {
    private final InMemoryNotificationRepo repo;

    public ActivityEventListener(InMemoryNotificationRepo repo) {
        this.repo = repo;
    }

    @KafkaListener(topics = "user.activity.created", groupId = "notification-service")
    public void handleActivityCreated(ConsumerRecord<String, Map<String,Object>> record) {
        Map<String,Object> event = record.value();
        Long userId = Long.valueOf(String.valueOf(event.get("userId")));
        String type = String.valueOf(event.get("activityType"));
        Double cf = Double.valueOf(String.valueOf(event.get("carbonFootprint")));
        String message = "New activity: %s (%.2f kg CO2e)".formatted(type, cf);
        repo.save(new Notification(null, userId, message));
    }
}
