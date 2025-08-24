package com.lite.ecotrack.tracking.api.dto;

public record CreateActivityRequest(Long userId, String activityType, Double carbonFootprint) {}
