package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.StatusReservation;

import java.time.LocalDate;

public record ReservedPropertyDto(
        Long bookingId,
        String accommodationId,
        StatusReservation statusReservation,
        LocalDate initialDate,
        LocalDate endDate,
        AccommodationDetailsDto accommodationDetails
) {
}
