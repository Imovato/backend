package br.edu.unipampa.imovato.cadastral.repository;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationFilterDTO;
import br.edu.unipampa.imovato.cadastral.entities.Accommodation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface AccommodationRepository extends JpaRepository<Accommodation, String>, JpaSpecificationExecutor<Accommodation>, AccommodationRepositoryCustom {

    boolean existsByZipCodeAndStreetNumber(String codeAddress, int streetNumber);


}
