package com.example.rent.dto;

import com.example.rent.enums.AccommodationType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AccommodationSearchRequestTeste {

    private static final BigDecimal MIL = new BigDecimal("1000");
    private static final BigDecimal DOIS_MIL = new BigDecimal("2000");

    @Test
    void deveUsarParametroPriceComoPrecoMaximoQuandoPriceMaxAusente() {
        AccommodationFilterDto filtro = filtro(requisicao(null, MIL, null));
        assertThat(filtro.priceMax()).isEqualTo(MIL);
    }

    @Test
    void devePreferirPriceMaxQuandoOsDoisForemInformados() {
        AccommodationFilterDto filtro = filtro(requisicao(DOIS_MIL, MIL, null));
        assertThat(filtro.priceMax()).isEqualTo(DOIS_MIL);
    }

    @Test
    void deveConverterTipoEmMinusculasEComEspacos() {
        assertThat(filtro(requisicao(null, null, " house ")).accommodationType()).isEqualTo(AccommodationType.HOUSE);
        assertThat(filtro(requisicao(null, null, "apartment")).accommodationType()).isEqualTo(AccommodationType.APARTMENT);
    }

    @Test
    void deveRetornarVazioQuandoTipoForInvalido() {
        assertThat(requisicao(null, null, "castelo").toFilter()).isEmpty();
    }

    @Test
    void deveIgnorarTipoAusenteOuEmBranco() {
        assertThat(filtro(requisicao(null, null, null)).accommodationType()).isNull();
        assertThat(filtro(requisicao(null, null, "  ")).accommodationType()).isNull();
    }

    @Test
    void deveRepassarOsDemaisFiltrosSemAlteracao() {
        AccommodationSearchRequest requisicao = new AccommodationSearchRequest("Porto Alegre", "RS", "Centro", MIL, DOIS_MIL,
                null, null, 3, true, false, true);
        AccommodationFilterDto filtro = filtro(requisicao);
        assertThat(filtro.city()).isEqualTo("Porto Alegre");
        assertThat(filtro.state()).isEqualTo("RS");
        assertThat(filtro.neighborhood()).isEqualTo("Centro");
        assertThat(filtro.priceMin()).isEqualTo(MIL);
        assertThat(filtro.maxOccupancyMin()).isEqualTo(3);
        assertThat(filtro.allowsPets()).isTrue();
        assertThat(filtro.allowsChildren()).isFalse();
        assertThat(filtro.isSharedHosting()).isTrue();
    }

    private AccommodationFilterDto filtro(AccommodationSearchRequest requisicao) {
        Optional<AccommodationFilterDto> filtro = requisicao.toFilter();
        assertThat(filtro).isPresent();
        return filtro.get();
    }

    private AccommodationSearchRequest requisicao(BigDecimal priceMax, BigDecimal price, String tipo) {
        return new AccommodationSearchRequest(null, null, null, null, priceMax, price, tipo, null, null, null, null);
    }
}
