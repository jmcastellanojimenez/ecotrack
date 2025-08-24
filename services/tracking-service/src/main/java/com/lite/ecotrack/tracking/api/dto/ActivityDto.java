package com.lite.ecotrack.tracking.api.dto;

import java.time.LocalDateTime;

public record ActivityDto(Long id, Long userId, String activityType, Double carbonFootprint, LocalDateTime timestamp) {}
