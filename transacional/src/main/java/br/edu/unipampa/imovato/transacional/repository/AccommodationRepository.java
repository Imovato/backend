package br.edu.unipampa.imovato.transacional.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccommodationRepository extends JpaRepository<Accommodation, String> {

}
