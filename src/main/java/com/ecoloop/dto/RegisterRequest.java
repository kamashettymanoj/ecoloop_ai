package com.ecoloop.dto;

import com.ecoloop.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name must be at most 120 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "A valid email is required")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8–72 characters")
        @Pattern(regexp = ".*[A-Za-z].*", message = "Password must contain at least one letter")
        @Pattern(regexp = ".*[0-9].*", message = "Password must contain at least one number")
        String password,

        @Size(max = 30, message = "Phone must be at most 30 characters")
        String phone,

        @Size(max = 160, message = "Company name must be at most 160 characters")
        String companyName,

        @Size(max = 255, message = "Location must be at most 255 characters")
        String location,

        Role role
) {
    public Role resolvedRole() {
        return role == null ? Role.BUYER : role;
    }
}
