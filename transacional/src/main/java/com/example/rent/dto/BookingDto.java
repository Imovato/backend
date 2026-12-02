package com.example.rent.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record BookingDto(
        @Schema(example = "accommodation-123") String accommodationId,
        @Schema(example = "[\"guest-456\", \"guest-789\"]") List<String> guestIds,
        @Schema(example = "3") Integer rentalMonths) {
}
