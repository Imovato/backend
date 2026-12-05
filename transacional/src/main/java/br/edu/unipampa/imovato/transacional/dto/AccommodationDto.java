package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccommodationDto(String id, Double price, int maxOccupancy, StatusAccommodation stats, long version) {
    public AccommodationDto(String id, Double price, int maxOccupancy, StatusAccommodation stats) {
        this(id, price, maxOccupancy, stats, 0L);
    }
}

