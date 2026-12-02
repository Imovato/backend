package com.example.rent.dto;

import com.example.rent.enums.UserType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserRequestDto(
        @NotBlank String email,
        @NotBlank String name,
        @NotBlank String userName,
        @NotBlank String cpf,
        @NotBlank String password,
        String role,
        UserType type,
        String phone,
        String address
) {
}
