package com.lite.ecotrack.notification.repo;

import com.lite.ecotrack.notification.domain.Notification;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryNotificationRepo {
    private final Map<Long, Notification> store = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);

    public Notification save(Notification n) {
        if (n.getId() == null) {
            n.setId(seq.getAndIncrement());
        }
        store.put(n.getId(), n);
        return n;
    }

    public Optional<Notification> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Notification> findByUserId(Long userId) {
        return store.values().stream().filter(n -> Objects.equals(n.getUserId(), userId))
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed()).toList();
    }
}
