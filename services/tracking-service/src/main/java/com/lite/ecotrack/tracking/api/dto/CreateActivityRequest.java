package com.lite.ecotrack.tracking.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateActivityRequest(
        @NotNull Long userId,
        @NotBlank String activityType,
        @NotNull @Min(0) Double carbonFootprint
) {}
