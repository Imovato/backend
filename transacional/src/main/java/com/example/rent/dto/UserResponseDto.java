package com.example.rent.dto;

import com.example.rent.enums.UserStats;
import com.example.rent.enums.UserType;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record UserResponseDto(
        @Schema(example = "user-123") String id,
        @Schema(example = "ana.silva") String userName,
        @Schema(example = "$2a$10$7EqJtq98hPqEX7fNZaFWoO5T6z4wQ2v2P0jC6rD4q9xJ5qH5sV7uW") String password,
        @Schema(example = "123.456.789-09") String cpf,
        @Schema(example = "ana.silva@example.com") String email,
        @Schema(example = "Ana Silva") String name,
        @Schema(example = "ROLE_GUEST") UserType type,
        @Schema(example = "AVAILABLE") UserStats stats,
        @Schema(example = "2026-01-15T14:30:00Z") @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'") LocalDateTime creationDate,
        @Schema(example = "2026-02-01T10:15:00Z") @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'") LocalDateTime lastUpdateDate
) {
}
