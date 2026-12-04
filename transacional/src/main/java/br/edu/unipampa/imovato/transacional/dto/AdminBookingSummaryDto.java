package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.StatusReservation;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AdminBookingSummaryDto(
        Long id,
        String accommodationId,
        String ownerId,
        String ownerName,
        String ownerEmail,
        StatusReservation status,
        LocalDate initialDate,
        LocalDate endDate,
        LocalDateTime creationDate,
        LocalDateTime expiresDate,
        int guestCount
) {}
