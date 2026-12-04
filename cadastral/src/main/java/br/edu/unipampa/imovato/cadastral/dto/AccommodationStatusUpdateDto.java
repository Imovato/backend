package br.edu.unipampa.imovato.cadastral.dto;

import br.edu.unipampa.imovato.cadastral.enums.AccommodationStats;

public record AccommodationStatusUpdateDto(String id, AccommodationStats stats) {
}

