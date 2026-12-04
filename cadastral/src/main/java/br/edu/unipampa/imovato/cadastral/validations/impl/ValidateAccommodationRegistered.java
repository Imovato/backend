package br.edu.unipampa.imovato.cadastral.validations.impl;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationRequestDTO;
import br.edu.unipampa.imovato.cadastral.enums.AccommodationType;
import br.edu.unipampa.imovato.cadastral.exceptions.ValidateRegisterException;
import br.edu.unipampa.imovato.cadastral.service.AccommodationService;
import br.edu.unipampa.imovato.cadastral.validations.ValidationsRegisterAccommodation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ValidateAccommodationRegistered implements ValidationsRegisterAccommodation {

    private final AccommodationService service;

    public ValidateAccommodationRegistered(AccommodationService service) {
        this.service = service;
    }

    @Override
    public void validate(AccommodationRequestDTO entity) {
        validate(entity, null);
    }

    @Override
    public void validateForUpdate(AccommodationRequestDTO entity, String currentId) {
        validate(entity, currentId);
    }

    private void validate(AccommodationRequestDTO entity, String currentId) {
        boolean alreadyRegistered = currentId == null
                ? service.existsByCodAddressAndNumber(entity.codAddress(), entity.streetNumber())
                : service.existsByCodAddressAndNumberAndIdNot(
                        entity.codAddress(), entity.streetNumber(), currentId);

        if (entity.accommodationType().equals(AccommodationType.HOUSE) && alreadyRegistered) {
			log.warn("Accommodation registration rejected: house is already registered");
            throw new ValidateRegisterException("HOUSE is already registered!");
        }

    }
}
