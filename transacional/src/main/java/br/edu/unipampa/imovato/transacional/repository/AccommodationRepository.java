package br.edu.unipampa.imovato.transacional.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;

import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface AccommodationRepository extends JpaRepository<Accommodation, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Accommodation a where a.id = :id")
    Optional<Accommodation> findByIdForUpdate(@Param("id") String id);

}
