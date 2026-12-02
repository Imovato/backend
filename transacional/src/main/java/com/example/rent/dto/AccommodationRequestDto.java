package com.example.rent.dto;

import com.example.rent.enums.AccommodationType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccommodationRequestDto(
        @Schema(example = "Apartamento ensolarado próximo ao centro") String title,
        @Schema(example = "Moinhos de Vento") String neighborhood,
        @Schema(example = "90570-080") String codAddress,
        @Schema(example = "Porto Alegre") String city,
        @Schema(example = "Apartamento confortável, com varanda e ótima iluminação natural.") String description,
        @Schema(example = "Rua Padre Chagas") String address,
        @Schema(example = "RS") String state,
        @Schema(example = "2500.50") BigDecimal price,
        @Schema(example = "123") int streetNumber,
        @Schema(example = "3") Integer imageQuantity,
        @Schema(example = "APARTMENT") AccommodationType accommodationType,
        @Schema(example = "4") Integer maxOccupancy,
        @Schema(example = "2") Integer roomCount,
        @Schema(example = "1") Integer bathroomCount,
        @Schema(example = "true") Boolean allowsPets,
        @Schema(example = "false") Boolean isSharedHosting,
        @Schema(example = "[\"https://images.example.com/accommodations/apto-123-1.jpg\", \"https://images.example.com/accommodations/apto-123-2.jpg\"]") List<String> imagesUrls
) {
}
