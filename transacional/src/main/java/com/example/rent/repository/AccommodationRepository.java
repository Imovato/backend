package com.example.rent.repository;

import com.example.rent.entities.Accommodation;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccommodationRepository extends JpaRepository<Accommodation, String>, JpaSpecificationExecutor<Accommodation> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Accommodation a where a.id = :id")
    Optional<Accommodation> findByIdForUpdate(@Param("id") String id);

    @Override
    @EntityGraph(attributePaths = "imagesUrls")
    List<Accommodation> findAll(Specification<Accommodation> especificacao, Sort ordenacao);

    boolean existsByZipCodeAndStreetNumber(String zipCode, int streetNumber);

    boolean existsByZipCodeAndStreetNumberAndIdNot(String zipCode, int streetNumber, String id);

}
