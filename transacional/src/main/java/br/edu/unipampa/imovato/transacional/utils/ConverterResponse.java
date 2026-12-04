package br.edu.unipampa.imovato.transacional.utils;

import br.edu.unipampa.imovato.transacional.dto.RentDto;
import br.edu.unipampa.imovato.transacional.entities.Rent;
import br.edu.unipampa.imovato.transacional.response.RentResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class ConverterResponse {

    public List<RentResponse> convertToRentResponseList(List<RentDto> rents) {
        return rents.stream().map(rent -> new RentResponse(
                rent.accommodation(),
                rent.startDateRent(),
                rent.endDateRent()
        )).collect(Collectors.toList());

    }

    public RentResponse convertToRentResponse (Rent rent) {
        return new RentResponse(
                rent.getAccommodation(),
                rent.getStartDateRent(),
                rent.getEndDateRent()

        );
    }
}
