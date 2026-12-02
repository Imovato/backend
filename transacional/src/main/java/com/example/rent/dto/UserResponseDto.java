package com.example.rent.dto;

import com.example.rent.enums.UserStats;
import com.example.rent.enums.UserType;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record UserResponseDto(
        String id,
        String userName,
        String password,
        String cpf,
        String email,
        String name,
        UserType type,
        UserStats stats,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'") LocalDateTime creationDate,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'") LocalDateTime lastUpdateDate
) {
}
