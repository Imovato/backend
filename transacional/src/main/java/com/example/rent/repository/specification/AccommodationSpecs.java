package com.example.rent.repository.specification;

import com.example.rent.dto.AccommodationFilterDto;
import com.example.rent.entities.Accommodation;
import com.example.rent.enums.StatusAccommodation;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class AccommodationSpecs {

    private AccommodationSpecs() {
    }

    public static Specification<Accommodation> from(AccommodationFilterDto filtro) {
        List<Specification<Accommodation>> condicoes = new ArrayList<>();
        condicoes.add(igual("status", StatusAccommodation.AVAILABLE));
        adicionarTextos(condicoes, filtro);
        adicionarPreco(condicoes, filtro);
        adicionarCaracteristicas(condicoes, filtro);
        return Specification.allOf(condicoes);
    }

    private static void adicionarTextos(List<Specification<Accommodation>> condicoes, AccommodationFilterDto filtro) {
        adicionarTexto(condicoes, "city", filtro.city());
        adicionarTexto(condicoes, "state", filtro.state());
        adicionarTexto(condicoes, "neighborhood", filtro.neighborhood());
    }

    private static void adicionarTexto(List<Specification<Accommodation>> condicoes, String campo, String valor) {
        if (valor != null && !valor.isBlank()) {
            condicoes.add(igual(campo, valor));
        }
    }

    private static void adicionarPreco(List<Specification<Accommodation>> condicoes, AccommodationFilterDto filtro) {
        if (filtro.priceMin() != null) {
            condicoes.add((raiz, consulta, construtor) -> construtor.greaterThanOrEqualTo(raiz.<BigDecimal>get("price"), filtro.priceMin()));
        }
        if (filtro.priceMax() != null) {
            condicoes.add((raiz, consulta, construtor) -> construtor.lessThanOrEqualTo(raiz.<BigDecimal>get("price"), filtro.priceMax()));
        }
    }

    private static void adicionarCaracteristicas(List<Specification<Accommodation>> condicoes, AccommodationFilterDto filtro) {
        if (filtro.accommodationType() != null) {
            condicoes.add(igual("type", filtro.accommodationType()));
        }
        if (filtro.maxOccupancyMin() != null) {
            condicoes.add((raiz, consulta, construtor) -> construtor.greaterThanOrEqualTo(raiz.<Integer>get("guestCapacity"), filtro.maxOccupancyMin()));
        }
        adicionarBooleano(condicoes, "allowsPets", filtro.allowsPets());
        adicionarBooleano(condicoes, "allowsChildren", filtro.allowsChildren());
        adicionarBooleano(condicoes, "sharedHosting", filtro.isSharedHosting());
    }

    private static void adicionarBooleano(List<Specification<Accommodation>> condicoes, String campo, Boolean valor) {
        if (valor != null) {
            condicoes.add(igual(campo, valor));
        }
    }

    private static Specification<Accommodation> igual(String campo, Object valor) {
        return (raiz, consulta, construtor) -> construtor.equal(raiz.get(campo), valor);
    }
}
