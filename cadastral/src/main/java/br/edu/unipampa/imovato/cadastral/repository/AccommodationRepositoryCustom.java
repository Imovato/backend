package br.edu.unipampa.imovato.cadastral.repository;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationFilterDTO;
import br.edu.unipampa.imovato.cadastral.entities.Accommodation;

import java.util.List;

public interface AccommodationRepositoryCustom {

    List<Accommodation> findByFilters(AccommodationFilterDTO filters);

    List<Accommodation> findByFilters(AccommodationFilterDTO filters, boolean availableOnly);
}
