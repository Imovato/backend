package com.example.rent.dto;

import com.example.rent.enums.AccommodationType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.Optional;

public record AccommodationSearchRequest(
        @Schema(example = "Porto Alegre") String city,
        @Schema(example = "RS") String state,
        @Schema(example = "Moinhos de Vento") String neighborhood,
        @Schema(example = "1500.00") BigDecimal priceMin,
        @Schema(example = "3000.00") BigDecimal priceMax,
        @Schema(example = "2500.00") BigDecimal price,
        @Schema(example = "APARTMENT") String accommodationType,
        @Schema(example = "2") Integer maxOccupancyMin,
        @Schema(example = "true") Boolean allowsPets,
        @Schema(example = "true") Boolean allowsChildren,
        @Schema(example = "false") Boolean isSharedHosting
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
