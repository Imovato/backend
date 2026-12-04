package br.edu.unipampa.imovato.transacional.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum StatusAccommodation {
    RENTED,
    BOOKING,
    AVAILABLE,
    UNAVAILABLE;

    @JsonCreator
    public static StatusAccommodation fromString(String value) {
        return StatusAccommodation.valueOf(value.toUpperCase());
    }
}
