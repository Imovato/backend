package com.example.rent.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum AccommodationType {
    APARTMENT,
    HOUSE;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static AccommodationType forValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return AccommodationType.valueOf(value.toUpperCase().trim());
    }
}
