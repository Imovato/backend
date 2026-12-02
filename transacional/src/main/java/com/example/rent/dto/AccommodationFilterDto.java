package com.example.rent.dto;

import com.example.rent.enums.AccommodationType;

import java.math.BigDecimal;

public record AccommodationFilterDto(
        String city,
        String state,
        String neighborhood,
        BigDecimal priceMin,
        BigDecimal priceMax,
        AccommodationType accommodationType,
        Integer maxOccupancyMin,
        Boolean allowsPets,
        Boolean allowsChildren,
        Boolean isSharedHosting
) {
}
