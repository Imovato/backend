package com.example.rent.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record JwtDto(
        @Schema(example = "eyJhbGciOiJIUzI1NiJ9.demo-token") String token,
        @Schema(example = "user-123") String userId,
        @Schema(example = "Bearer") String type) {

    private static final String TIPO_PADRAO = "Bearer";

    public JwtDto(String token, String userId) {
        this(token, userId, TIPO_PADRAO);
    }
}
