package com.example.rent.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record GuestCountResponseDto(
        @Schema(example = "654") String reservationId,
        @Schema(example = "3") long guestCount
) {
}

