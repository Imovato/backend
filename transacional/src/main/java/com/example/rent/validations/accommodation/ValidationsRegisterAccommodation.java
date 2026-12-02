package com.example.rent.validations.accommodation;

import com.example.rent.dto.AccommodationRequestDto;

public interface ValidationsRegisterAccommodation {

    void validate(AccommodationRequestDto acomodacao, String idAtual);
}
