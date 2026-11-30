package com.ecoloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiSearchRequest(
        @NotBlank(message = "Query is required")
        @Size(max = 500, message = "Query must be at most 500 characters")
        String query,

        Long categoryId,

        Integer limit
) {
}
