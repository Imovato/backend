package com.example.rent.dto;

import com.example.rent.enums.StatusReservation;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record ReservedPropertyDto(
        @Schema(example = "654") Long bookingId,
        @Schema(example = "accommodation-123") String accommodationId,
        @Schema(example = "CONFIRMED") StatusReservation statusReservation,
        @Schema(example = "2026-03-01") LocalDate initialDate,
        @Schema(example = "2026-06-01") LocalDate endDate,
        AccommodationResponseDto accommodationDetails
) {
}
