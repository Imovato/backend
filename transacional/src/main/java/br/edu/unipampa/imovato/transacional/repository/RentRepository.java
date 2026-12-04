package br.edu.unipampa.imovato.transacional.repository;

import br.edu.unipampa.imovato.transacional.dto.RentDto;
import br.edu.unipampa.imovato.transacional.entities.Rent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RentRepository extends JpaRepository<Rent, Long> {

}
