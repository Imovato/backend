package com.example.rent.dto;

import com.example.rent.enums.AccommodationType;

import java.math.BigDecimal;
import java.util.Optional;

public record AccommodationSearchRequest(
        String city,
        String state,
        String neighborhood,
        BigDecimal priceMin,
        BigDecimal priceMax,
        BigDecimal price,
        String accommodationType,
        Integer maxOccupancyMin,
        Boolean allowsPets,
        Boolean allowsChildren,
        Boolean isSharedHosting
) {

    public Optional<AccommodationFilterDto> toFilter() {
        Optional<AccommodationType> tipo = converterTipo();
        if (tipo.isEmpty() && temTipoInformado()) {
            return Optional.empty();
        }
        return Optional.of(new AccommodationFilterDto(city, state, neighborhood, priceMin, precoMaximoEfetivo(),
                tipo.orElse(null), maxOccupancyMin, allowsPets, allowsChildren, isSharedHosting));
    }

    private boolean temTipoInformado() {
        return accommodationType != null && !accommodationType.isBlank();
    }

    private BigDecimal precoMaximoEfetivo() {
        return priceMax != null ? priceMax : price;
    }

    private Optional<AccommodationType> converterTipo() {
        if (!temTipoInformado()) {
            return Optional.empty();
        }
        try {
            return Optional.of(AccommodationType.valueOf(accommodationType.trim().toUpperCase()));
        } catch (IllegalArgumentException excecao) {
            return Optional.empty();
        }
    }
}
