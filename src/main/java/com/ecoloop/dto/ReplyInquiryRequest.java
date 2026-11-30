package com.ecoloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReplyInquiryRequest(
        @NotBlank(message = "Reply is required")
        @Size(max = 2000)
        String reply
) {
}
