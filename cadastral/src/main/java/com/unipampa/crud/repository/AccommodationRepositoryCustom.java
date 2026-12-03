package com.unipampa.crud.repository;

import com.unipampa.crud.dto.AccommodationFilterDTO;
import com.unipampa.crud.entities.Accommodation;

import java.util.List;

public interface AccommodationRepositoryCustom {

    List<Accommodation> findByFilters(AccommodationFilterDTO filters);
}
