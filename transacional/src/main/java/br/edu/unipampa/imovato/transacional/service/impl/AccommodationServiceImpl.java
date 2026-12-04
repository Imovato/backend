package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import br.edu.unipampa.imovato.transacional.service.AccommodationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AccommodationServiceImpl implements AccommodationService {

    private final AccommodationRepository accommodationRepository;

    @Override
    public Optional<Accommodation> findAccommodationById(String id) {
        return accommodationRepository.findById(id);
    }


    @Override
    public void changeStatusForRented(Accommodation accommodation) {
        accommodationRepository.save(accommodation);
    }



}
