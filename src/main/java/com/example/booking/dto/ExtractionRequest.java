package com.example.booking.dto;

import jakarta.validation.constraints.NotBlank;

public record ExtractionRequest(
        @NotBlank(message = "Raw text input is required for extraction")
        String rawText
) {}
