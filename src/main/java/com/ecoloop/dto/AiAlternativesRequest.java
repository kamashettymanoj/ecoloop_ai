package com.ecoloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiAlternativesRequest(
        @NotBlank(message = "Material is required")
        @Size(max = 160)
        String material
) {
}
