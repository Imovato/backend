package br.edu.unipampa.imovato.cadastral.validations;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationRequestDTO;

public interface ValidationsRegisterAccommodation {

    void validate(AccommodationRequestDTO accommodationDTO);

    default void validateForUpdate(AccommodationRequestDTO accommodationDTO, String currentId) {
        validate(accommodationDTO);
    }
}
