package br.edu.unipampa.imovato.transacional.dto;

public record GuestCountResponseDto(
        String reservationId,
        long guestCount
) {
}

