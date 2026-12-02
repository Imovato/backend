package com.example.rent.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ErrorResponse(
        @Schema(example = "Email is already registered!") String message,
        @Schema(example = "2026-02-01T10:15:00") LocalDateTime timestamp) {
}
