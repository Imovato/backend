package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.StatusReservation;

import java.time.LocalDate;

public record AdminBookingFilter(
        StatusReservation status,
        String accommodationId,
        String ownerId,
        LocalDate startDateFrom,
        LocalDate startDateTo,
        LocalDate endDateFrom,
        LocalDate endDateTo
) {}
