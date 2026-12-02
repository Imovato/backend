package com.example.rent.dto;

import com.example.rent.enums.InviteStatus;
import io.swagger.v3.oas.annotations.media.Schema;

public record InviteRespondResponseDto(
        @Schema(example = "invite-321") String inviteId,
        @Schema(example = "ACCEPTED") InviteStatus status) {
}

