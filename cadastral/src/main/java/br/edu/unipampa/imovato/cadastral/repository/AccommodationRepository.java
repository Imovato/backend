package br.edu.unipampa.imovato.cadastral.repository;

import br.edu.unipampa.imovato.cadastral.entities.Accommodation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AccommodationRepository extends JpaRepository<Accommodation, String>, JpaSpecificationExecutor<Accommodation>, AccommodationRepositoryCustom {

    boolean existsByZipCodeAndStreetNumber(String codeAddress, int streetNumber);

    boolean existsByZipCodeAndStreetNumberAndIdNot(String codeAddress, int streetNumber, String id);


}
