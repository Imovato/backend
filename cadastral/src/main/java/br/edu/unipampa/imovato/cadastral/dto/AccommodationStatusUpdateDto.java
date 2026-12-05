package br.edu.unipampa.imovato.cadastral.dto;

public record AccommodationStatusUpdateDto(String id, boolean available, long version) {
    public AccommodationStatusUpdateDto(String id, boolean available) {
        this(id, available, System.currentTimeMillis());
    }
}

