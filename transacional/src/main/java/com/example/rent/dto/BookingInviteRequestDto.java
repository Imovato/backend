package com.example.rent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record BookingInviteRequestDto(@Schema(example = "guest-456") @NotBlank String guestId) {
}

