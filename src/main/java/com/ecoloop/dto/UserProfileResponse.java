package com.ecoloop.dto;

import com.ecoloop.entity.Role;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Profile of the authenticated user. Never includes the password hash. */
public record UserProfileResponse(
        Long id,
        String name,
        String email,
        String phone,
        String companyName,
        String location,
        BigDecimal latitude,
        BigDecimal longitude,
        Role role,
        boolean active,
        OffsetDateTime createdAt
) {
}
