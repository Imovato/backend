package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;

public record AccommodationStatusUpdateDto(String id, StatusAccommodation stats) {
}

