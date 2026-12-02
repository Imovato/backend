package com.example.rent.dto;

import com.example.rent.enums.InviteStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingInviteResponseDto(
        @Schema(example = "invite-321") String inviteId,
        @Schema(example = "booking-654") String bookingId,
        @Schema(example = "guest-456") String guestId,
        @Schema(example = "PENDING") InviteStatus status,
        @Schema(example = "625.00") BigDecimal shareAmount,
        @Schema(example = "2026-02-10T23:59:59") LocalDateTime deadline
) {
}

