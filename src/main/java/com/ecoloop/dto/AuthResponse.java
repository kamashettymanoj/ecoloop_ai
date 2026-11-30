package com.ecoloop.dto;

import com.ecoloop.entity.Role;

import java.time.OffsetDateTime;

public record AuthResponse(
        String token,
        Long id,
        String name,
        String email,
        Role role,
        OffsetDateTime createdAt
) {
}
