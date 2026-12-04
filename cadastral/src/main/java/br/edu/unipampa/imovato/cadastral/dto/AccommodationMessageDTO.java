package br.edu.unipampa.imovato.cadastral.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AccommodationMessageDTO {
    private BigDecimal price;
    private int maxOccupancy;
}
