package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.StatusReservation;

public record BookingCancellationResponseDto(Long bookingId, StatusReservation status) {
}
