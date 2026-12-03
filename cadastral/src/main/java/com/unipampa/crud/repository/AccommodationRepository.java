package com.unipampa.crud.repository;

import com.unipampa.crud.dto.AccommodationFilterDTO;
import com.unipampa.crud.entities.Accommodation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface AccommodationRepository extends JpaRepository<Accommodation, String>, JpaSpecificationExecutor<Accommodation>, AccommodationRepositoryCustom {

    boolean existsByZipCodeAndStreetNumber(String codeAddress, int streetNumber);


}
