package com.ecoloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiClassifyRequest(
        @NotBlank(message = "Material name is required")
        @Size(max = 160)
        String materialName,

        @Size(max = 2000)
        String description
) {
}
