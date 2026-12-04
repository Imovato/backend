package br.edu.unipampa.imovato.transacional.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;

public interface AccommodationRepository extends JpaRepository<Accommodation, String> {

}
