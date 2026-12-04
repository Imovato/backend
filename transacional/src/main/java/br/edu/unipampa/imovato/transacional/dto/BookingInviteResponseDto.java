package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.InviteStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingInviteResponseDto(
        String inviteId,
        String bookingId,
        String guestId,
        String guestName,
        String guestEmail,
        InviteStatus status,
        BigDecimal shareAmount,
        LocalDateTime deadline,
        boolean paid,
        boolean owner
) {
}

