package com.ecoloop.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
// import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120)
        String name,

        @Email(message = "A valid email is required")
        String email,

        @Size(max = 30)
        String phone,

        @Size(max = 160)
        String companyName,

        @Size(max = 255)
        String location
) {
}
