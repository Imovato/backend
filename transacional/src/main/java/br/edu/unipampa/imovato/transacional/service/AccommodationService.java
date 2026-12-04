package br.edu.unipampa.imovato.transacional.service;

import br.edu.unipampa.imovato.transacional.entities.Accommodation;

import java.util.Optional;

public interface AccommodationService {
    Optional<Accommodation> findAccommodationById(String id);

    void changeStatusForRented(Accommodation accommodation);
}
