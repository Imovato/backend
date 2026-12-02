package com.example.rent.dto;

public record JwtDto(String token, String userId, String type) {

    private static final String TIPO_PADRAO = "Bearer";

    public JwtDto(String token, String userId) {
        this(token, userId, TIPO_PADRAO);
    }
}
