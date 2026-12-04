package br.edu.unipampa.imovato.cadastral.validations.impl;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationDTO;
import br.edu.unipampa.imovato.cadastral.dto.AccommodationRequestDTO;
import br.edu.unipampa.imovato.cadastral.enums.AccommodationType;
import br.edu.unipampa.imovato.cadastral.exceptions.ValidateRegisterException;
import br.edu.unipampa.imovato.cadastral.service.AccommodationService;
import br.edu.unipampa.imovato.cadastral.validations.ValidationsRegisterAccommodation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ValidateAccommodationRegistered implements ValidationsRegisterAccommodation {

    @Autowired
    private AccommodationService service;

    @Override
    public void validate(AccommodationRequestDTO entity) {
        if (entity.accommodationType().equals(AccommodationType.HOUSE)
                && service.existsByCodAddressAndNumber(entity.codAddress(), entity.streetNumber())) {
            log.error("HOUSE {} is already registered!", entity.description());
            throw new ValidateRegisterException("HOUSE is already registered!");
        }

    }
}
