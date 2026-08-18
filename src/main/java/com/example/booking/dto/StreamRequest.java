package com.example.booking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record StreamRequest(
        @NotBlank(message = "Prompt string must not be empty")
        String prompt,

        @Min(value = 0, message = "Temperature must be >= 0.0")
        @Max(value = 2, message = "Temperature must be <= 2.0")
        Double temperature,

        @Min(value = 1, message = "MaxTokens must be at least 1")
        Integer maxTokens
) {}
