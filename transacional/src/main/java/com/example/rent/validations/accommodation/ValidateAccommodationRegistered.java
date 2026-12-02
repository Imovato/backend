package com.example.rent.validations.accommodation;

import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.enums.AccommodationType;
import com.example.rent.exceptions.ValidateRegisterException;
import com.example.rent.repository.AccommodationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Log4j2
@Component
@RequiredArgsConstructor
public class ValidateAccommodationRegistered implements ValidationsRegisterAccommodation {

    private static final String MENSAGEM = "HOUSE is already registered!";

    private final AccommodationRepository accommodationRepository;

    @Override
    public void validate(AccommodationRequestDto acomodacao, String idAtual) {
        if (acomodacao.accommodationType() != AccommodationType.HOUSE || mantemOEnderecoAtual(acomodacao, idAtual)) {
            return;
        }
        if (accommodationRepository.existsByZipCodeAndStreetNumberAndIdNot(acomodacao.codAddress(), acomodacao.streetNumber(), idAtual)) {
            log.warn("HOUSE {} já está cadastrada", acomodacao.description());
            throw new ValidateRegisterException(MENSAGEM);
        }
    }

    private boolean mantemOEnderecoAtual(AccommodationRequestDto acomodacao, String idAtual) {
        return accommodationRepository.findById(idAtual)
                .map(atual -> Objects.equals(atual.getZipCode(), acomodacao.codAddress()) && atual.getStreetNumber() == acomodacao.streetNumber())
                .orElse(false);
    }
}
