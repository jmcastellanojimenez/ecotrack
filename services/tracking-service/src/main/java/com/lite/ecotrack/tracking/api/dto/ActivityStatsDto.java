package com.lite.ecotrack.tracking.api.dto;

public record ActivityStatsDto(Long userId, long count, double totalCarbonFootprint, double averageCarbonFootprint) {}
