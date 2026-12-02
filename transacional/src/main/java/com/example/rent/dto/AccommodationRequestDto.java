package com.example.rent.dto;

import com.example.rent.enums.AccommodationType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccommodationRequestDto(
        String title,
        String neighborhood,
        String codAddress,
        String city,
        String description,
        String address,
        String state,
        BigDecimal price,
        int streetNumber,
        Integer imageQuantity,
        AccommodationType accommodationType,
        Integer maxOccupancy,
        Integer roomCount,
        Integer bathroomCount,
        Boolean allowsPets,
        Boolean isSharedHosting,
        List<String> imagesUrls
) {
}
