package com.example.rent.dto;

import com.example.rent.enums.UserType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserRequestDto(
        @Schema(example = "ana.silva@example.com") @NotBlank String email,
        @Schema(example = "Ana Silva") @NotBlank String name,
        @Schema(example = "ana.silva") @NotBlank String userName,
        @Schema(example = "123.456.789-09") @NotBlank String cpf,
        @Schema(example = "Senha@123") @NotBlank String password,
        @Schema(example = "GUEST") String role,
        @Schema(example = "ROLE_GUEST") UserType type,
        @Schema(example = "+55 51 99999-1234") String phone,
        @Schema(example = "Rua das Flores, 123, Porto Alegre - RS") String address
) {
}
