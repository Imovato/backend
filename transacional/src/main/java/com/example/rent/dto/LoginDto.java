package com.example.rent.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginDto(String username, @NotBlank String email, @NotBlank String password) {
}
