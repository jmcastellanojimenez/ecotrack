package com.lite.ecotrack.user.api.dto;

import java.time.LocalDateTime;

public record UserDto(Long id, String email, String name, LocalDateTime createdAt) {}
