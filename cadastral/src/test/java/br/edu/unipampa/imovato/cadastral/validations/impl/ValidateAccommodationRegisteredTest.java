package br.edu.unipampa.imovato.cadastral.validations.impl;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationDTO;
import br.edu.unipampa.imovato.cadastral.dto.AccommodationRequestDTO;
import br.edu.unipampa.imovato.cadastral.enums.AccommodationType;
import br.edu.unipampa.imovato.cadastral.exceptions.ValidateRegisterException;
import br.edu.unipampa.imovato.cadastral.service.AccommodationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ValidateAccommodationRegisteredTest {

    @Mock
    private AccommodationService service;

    @InjectMocks
    private ValidateAccommodationRegistered validateAccommodation;

    private AccommodationRequestDTO dtoHouse;

    @BeforeEach
    void setUp() {
        dtoHouse = new AccommodationRequestDTO(
                "Beautiful House",
                "Downtown",
                "ADDR123",
                "Springfield",
                "A spacious house with a garden",
                "123 Main St",
                "NY",
                new BigDecimal("250000.00"),
                5,
                5,
                AccommodationType.HOUSE,
                5,
                3,
                2,
                true,
                false,
                List.of("https://img.com/1.jpg", "https://img.com/2.jpg")
        );
    }

    @Test
    void shouldValidateSuccessWhenHouseNotRegistered() {
        when(service.existsByCodAddressAndNumber(dtoHouse.codAddress(), dtoHouse.streetNumber())).thenReturn(false);

        assertDoesNotThrow(() -> validateAccommodation.validate(dtoHouse));

        verify(service).existsByCodAddressAndNumber(dtoHouse.codAddress(), dtoHouse.streetNumber());
    }

    @Test
    void testValidateFailureWhenHouseAlreadyRegistered() {
        when(service.existsByCodAddressAndNumber(dtoHouse.codAddress(), dtoHouse.streetNumber())).thenReturn(true);

        ValidateRegisterException exception = assertThrows(ValidateRegisterException.class, () -> {
            validateAccommodation.validate(dtoHouse);
        });

        assertEquals("HOUSE is already registered!", exception.getMessage());
        verify(service).existsByCodAddressAndNumber(dtoHouse.codAddress(), dtoHouse.streetNumber());
    }

}