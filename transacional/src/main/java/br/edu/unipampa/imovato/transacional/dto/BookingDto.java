package br.edu.unipampa.imovato.transacional.dto;

import java.util.List;

public record BookingDto(String accommodationId, List<String> guestIds, Integer rentalMonths) {
}
