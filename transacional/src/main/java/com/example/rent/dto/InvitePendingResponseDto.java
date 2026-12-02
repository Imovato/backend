package com.example.rent.dto;

import com.example.rent.enums.InviteStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InvitePendingResponseDto(
        @Schema(example = "invite-321") String inviteId,
        @Schema(example = "booking-654") String bookingId,
        @Schema(example = "Apartamento ensolarado próximo ao centro") String propertyTitle,
        @Schema(example = "Rua Padre Chagas, 123 - Porto Alegre - RS") String propertyAddress,
        @Schema(example = "Carlos Oliveira") String hostName,
        @Schema(example = "625.00") BigDecimal shareAmount,
        @Schema(example = "2500.00") BigDecimal totalAmount,
        @Schema(example = "4") Integer totalParticipants,
        @Schema(example = "2026-03-01T15:00:00") LocalDateTime checkInDate,
        @Schema(example = "2026-06-01T11:00:00") LocalDateTime checkOutDate,
        @Schema(example = "2026-02-10T23:59:59") LocalDateTime deadline,
        @Schema(example = "PENDING") InviteStatus status
) {
}

