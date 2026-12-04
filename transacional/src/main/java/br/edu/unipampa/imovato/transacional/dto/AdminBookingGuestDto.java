package br.edu.unipampa.imovato.transacional.dto;

import java.time.LocalDateTime;

public record AdminBookingGuestDto(
        String guestId,
        String name,
        String email,
        boolean paid,
        LocalDateTime paymentDate
) {}
