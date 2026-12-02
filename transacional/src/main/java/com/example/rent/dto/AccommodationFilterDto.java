package com.example.rent.dto;

import com.example.rent.enums.AccommodationType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record AccommodationFilterDto(
        @Schema(example = "Porto Alegre") String city,
        @Schema(example = "RS") String state,
        @Schema(example = "Moinhos de Vento") String neighborhood,
        @Schema(example = "1500.00") BigDecimal priceMin,
        @Schema(example = "3000.00") BigDecimal priceMax,
        @Schema(example = "APARTMENT") AccommodationType accommodationType,
        @Schema(example = "2") Integer maxOccupancyMin,
        @Schema(example = "true") Boolean allowsPets,
        @Schema(example = "true") Boolean allowsChildren,
        @Schema(example = "false") Boolean isSharedHosting
) {
}
