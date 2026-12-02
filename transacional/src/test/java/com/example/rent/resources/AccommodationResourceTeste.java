package com.example.rent.resources;

import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.dto.AccommodationResponseDto;
import com.example.rent.entities.Accommodation;
import com.example.rent.enums.AccommodationType;
import com.example.rent.mapper.AccommodationMapper;
import com.example.rent.service.AccommodationService;
import com.example.rent.utils.AccommodationFormParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccommodationResourceTeste {

    private static final String DADOS = "{\"title\":\"Casa\",\"accommodationType\":\"house\",\"streetNumber\":1}";
    private static final MultipartFile[] IMAGENS = {new MockMultipartFile("images", "a.jpg", "image/jpeg", new byte[]{1})};

    private AccommodationService servico;
    private AccommodationResource resource;

    @BeforeEach
    void prepararResource() {
        servico = Mockito.mock(AccommodationService.class);
        resource = new AccommodationResource(servico, new AccommodationMapper(), new AccommodationFormParser());
    }

    @Test
    void deveRetornar201ComLocationAoCriarAcomodacao() {
        when(servico.create(any(AccommodationRequestDto.class), any())).thenReturn(acomodacao());
        ResponseEntity<AccommodationResponseDto> resposta = resource.save(DADOS, IMAGENS);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resposta.getHeaders().getLocation()).hasToString("/accommodations/acc-1");
        assertThat(resposta.getBody().accommodationType()).isEqualTo(AccommodationType.HOUSE);
    }

    @Test
    void deveRepassarOTipoJaEmMaiusculasAoServico() {
        when(servico.create(any(AccommodationRequestDto.class), any())).thenReturn(acomodacao());
        resource.save(DADOS, IMAGENS);
        verify(servico).create(Mockito.argThat(dto -> dto.accommodationType() == AccommodationType.HOUSE), eq(List.of(IMAGENS)));
    }

    @Test
    void deveAtualizarSemImagensPassandoListaVazia() {
        when(servico.update(eq("acc-1"), any(AccommodationRequestDto.class), eq(List.of()))).thenReturn(acomodacao());
        ResponseEntity<AccommodationResponseDto> resposta = resource.updateAccommodation("acc-1", DADOS, null);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resposta.getBody().id()).isEqualTo("acc-1");
    }

    @Test
    void deveRetornar204AoDesativarAcomodacao() {
        ResponseEntity<Void> resposta = resource.deleteAccommodation("acc-1");
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(servico).delete("acc-1");
    }

    @Test
    void deveListarTodasComoDto() {
        when(servico.findAll()).thenReturn(List.of(acomodacao()));
        assertThat(resource.findAll().getBody()).extracting(AccommodationResponseDto::id).containsExactly("acc-1");
    }

    @Test
    void deveBuscarPorIdComoDto() {
        when(servico.findByIdOrThrow("acc-1")).thenReturn(acomodacao());
        assertThat(resource.getById("acc-1").getBody().id()).isEqualTo("acc-1");
    }

    private Accommodation acomodacao() {
        return Accommodation.builder().id("acc-1").title("Casa").type(AccommodationType.HOUSE).build();
    }
}
