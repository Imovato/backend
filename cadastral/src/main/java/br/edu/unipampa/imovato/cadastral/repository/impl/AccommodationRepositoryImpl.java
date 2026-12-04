package br.edu.unipampa.imovato.cadastral.repository.impl;

import br.edu.unipampa.imovato.cadastral.dto.AccommodationFilterDTO;
import br.edu.unipampa.imovato.cadastral.entities.Accommodation;
import br.edu.unipampa.imovato.cadastral.enums.AccommodationStats;
import br.edu.unipampa.imovato.cadastral.repository.AccommodationRepositoryCustom;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class AccommodationRepositoryImpl implements AccommodationRepositoryCustom {

    private final EntityManager entityManager;

    public AccommodationRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Accommodation> findByFilters(AccommodationFilterDTO filters) {
        return findByFilters(filters, true);
    }

    @Override
    public List<Accommodation> findByFilters(AccommodationFilterDTO filters, boolean availableOnly) {
        var builder = entityManager.getCriteriaBuilder();
        var query = builder.createQuery(Accommodation.class);
        var root = query.from(Accommodation.class);
        var predicates = new ArrayList<Predicate>();

        if (availableOnly) {
            predicates.add(builder.equal(root.get("stats"), AccommodationStats.AVAILABLE));
        }
        if (filters.city() != null && !filters.city().isBlank()) {
            predicates.add(builder.equal(root.get("city"), filters.city()));
        }
        if (filters.state() != null && !filters.state().isBlank()) {
            predicates.add(builder.equal(root.get("state"), filters.state()));
        }
        if (filters.neighborhood() != null && !filters.neighborhood().isBlank()) {
            predicates.add(builder.equal(root.get("neighborhood"), filters.neighborhood()));
        }
        if (filters.accommodationType() != null) {
            predicates.add(builder.equal(root.get("type"), filters.accommodationType()));
        }
        if (filters.priceMin() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get("price"), filters.priceMin()));
        }
        if (filters.priceMax() != null) {
            predicates.add(builder.lessThanOrEqualTo(root.get("price"), filters.priceMax()));
        }
        if (filters.maxOccupancyMin() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get("maxOccupancy"), filters.maxOccupancyMin()));
        }
        if (filters.allowsPets() != null) {
            predicates.add(builder.equal(root.get("allowsPets"), filters.allowsPets()));
        }
        if (filters.allowsChildren() != null) {
            predicates.add(builder.equal(root.get("allowsChildren"), filters.allowsChildren()));
        }
        if (filters.isSharedHosting() != null) {
            predicates.add(builder.equal(root.get("isSharedHosting"), filters.isSharedHosting()));
        }

        query.where(builder.and(predicates.toArray(new Predicate[0])));
        return entityManager.createQuery(query).getResultList();
    }
}
