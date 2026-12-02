package com.example.rent.mapper;

import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.dto.AccommodationResponseDto;
import com.example.rent.entities.Accommodation;
import com.example.rent.enums.AccommodationType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AccommodationMapperTeste {

    private final AccommodationMapper mapper = new AccommodationMapper();

    @Test
    void deveMapearRequisicaoParaEntidade() {
        Accommodation entidade = mapper.toEntity(requisicao());
        assertThat(entidade.getZipCode()).isEqualTo("90010-000");
        assertThat(entidade.getType()).isEqualTo(AccommodationType.HOUSE);
        assertThat(entidade.getGuestCapacity()).isEqualTo(4);
        assertThat(entidade.isSharedHosting()).isTrue();
        assertThat(entidade.isAllowsPets()).isFalse();
        assertThat(entidade.getPrice()).isEqualByComparingTo("2500.00");
    }

    @Test
    void deveTratarCamposNumericosEBooleanosAusentesComoPadrao() {
        Accommodation entidade = mapper.toEntity(new AccommodationRequestDto("T", null, null, null, null, null, null, null, 0, null, null, null, null, null, null, null, null));
        assertThat(entidade.getGuestCapacity()).isZero();
        assertThat(entidade.getRoomCount()).isZero();
        assertThat(entidade.isSharedHosting()).isFalse();
    }

    @Test
    void deveMapearEntidadeParaRespostaSemHostIdENemStatus() {
        Accommodation entidade = mapper.toEntity(requisicao());
        entidade.setId("acc-1");
        entidade.setHostId("host-1");
        entidade.setImagesUrls(List.of("a.jpg", "b.jpg"));
        AccommodationResponseDto resposta = mapper.toResponse(entidade);
        assertThat(resposta.id()).isEqualTo("acc-1");
        assertThat(resposta.codAddress()).isEqualTo("90010-000");
        assertThat(resposta.accommodationType()).isEqualTo(AccommodationType.HOUSE);
        assertThat(resposta.imageQuantity()).isEqualTo(2);
        assertThat(resposta.imagesUrls()).containsExactly("a.jpg", "b.jpg");
        assertThat(nomesDosCampos()).doesNotContain("hostId", "stats", "status");
    }

    @Test
    void deveAtualizarSomenteCamposDeNegocioPreservandoIdentidadeEStatus() {
        Accommodation entidade = mapper.toEntity(requisicao());
        entidade.setId("acc-1");
        entidade.setHostId("host-1");
        mapper.updateEntity(new AccommodationRequestDto("Novo", null, "11111-111", "Pelotas", null, null, "RS", BigDecimal.TEN, 9, 1, AccommodationType.APARTMENT, 2, 1, 1, true, false, null), entidade);
        assertThat(entidade.getTitle()).isEqualTo("Novo");
        assertThat(entidade.getType()).isEqualTo(AccommodationType.APARTMENT);
        assertThat(entidade.getId()).isEqualTo("acc-1");
        assertThat(entidade.getHostId()).isEqualTo("host-1");
    }

    private List<String> nomesDosCampos() {
        return Arrays.stream(AccommodationResponseDto.class.getRecordComponents()).map(RecordComponent::getName).toList();
    }

    private AccommodationRequestDto requisicao() {
        return new AccommodationRequestDto("Casa", "Centro", "90010-000", "Porto Alegre", "Descricao", "Rua A", "RS",
                new BigDecimal("2500.00"), 12, 3, AccommodationType.HOUSE, 4, 2, 1, false, true, null);
    }
}
