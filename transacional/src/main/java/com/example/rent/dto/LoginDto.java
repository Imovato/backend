package com.example.rent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginDto(
        @Schema(example = "ana.silva@example.com") String username,
        @Schema(example = "ana.silva@example.com") @NotBlank String email,
        @Schema(example = "Senha@123") @NotBlank String password) {
}
