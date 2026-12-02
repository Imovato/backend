package com.example.rent.dto;

import com.example.rent.enums.InviteStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record InviteRespondRequestDto(@Schema(example = "ACCEPTED") @NotNull InviteStatus action) {
}

