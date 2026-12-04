package br.edu.unipampa.imovato.transacional.validations.impl;

import br.edu.unipampa.imovato.transacional.dto.RentDto;
import br.edu.unipampa.imovato.transacional.validations.DateValidations;
import org.springframework.stereotype.Component;

@Component
public class ValidateStartDate implements DateValidations {
    @Override
    public void validate(RentDto dto) {
        if(dto.startDateRent().isAfter(dto.endDateRent())){
            throw new IllegalArgumentException("A data de início deve ser anterior à data do fim.");
        }
    }
}
