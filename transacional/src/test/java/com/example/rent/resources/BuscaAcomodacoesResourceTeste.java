package com.example.rent.resources;

import com.example.rent.dto.AccommodationFilterDto;
import com.example.rent.dto.AccommodationResponseDto;
import com.example.rent.dto.AccommodationSearchRequest;
import com.example.rent.entities.Accommodation;
import com.example.rent.enums.AccommodationType;
import com.example.rent.mapper.AccommodationMapper;
import com.example.rent.service.AccommodationService;
import com.example.rent.utils.AccommodationFormParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BuscaAcomodacoesResourceTeste {

    private AccommodationService servico;
    private AccommodationResource resource;

    @BeforeEach
    void prepararResource() {
        servico = Mockito.mock(AccommodationService.class);
        resource = new AccommodationResource(servico, new AccommodationMapper(), new AccommodationFormParser());
    }

    @Test
    void deveRetornarListaVaziaSemConsultarOServicoQuandoTipoForInvalido() {
        ResponseEntity<List<AccommodationResponseDto>> resposta = resource.searchWithFilters(requisicao("castelo"));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resposta.getBody()).isEmpty();
        verify(servico, never()).findByFilters(any());
    }

    @Test
    void deveConsultarOServicoComOFiltroConvertidoEMapearParaDto() {
        when(servico.findByFilters(any())).thenReturn(List.of(Accommodation.builder().id("acc-1").type(AccommodationType.HOUSE).build()));
        ResponseEntity<List<AccommodationResponseDto>> resposta = resource.searchWithFilters(requisicao("house"));
        ArgumentCaptor<AccommodationFilterDto> filtro = ArgumentCaptor.forClass(AccommodationFilterDto.class);
        verify(servico).findByFilters(filtro.capture());
        assertThat(filtro.getValue().accommodationType()).isEqualTo(AccommodationType.HOUSE);
        assertThat(resposta.getBody()).extracting(AccommodationResponseDto::id).containsExactly("acc-1");
    }

    @Test
    void deveRetornarListaVaziaQuandoNadaCorresponder() {
        when(servico.findByFilters(any())).thenReturn(List.of());
        assertThat(resource.searchWithFilters(requisicao(null)).getBody()).isEmpty();
    }

    private AccommodationSearchRequest requisicao(String tipo) {
        return new AccommodationSearchRequest(null, null, null, null, null, null, tipo, null, null, null, null);
    }
}
