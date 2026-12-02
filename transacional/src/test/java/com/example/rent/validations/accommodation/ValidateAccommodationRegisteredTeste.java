package com.example.rent.validations.accommodation;

import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.entities.Accommodation;
import com.example.rent.enums.AccommodationType;
import com.example.rent.exceptions.ValidateRegisterException;
import com.example.rent.repository.AccommodationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ValidateAccommodationRegisteredTeste {

    private static final String CEP = "90010-000";
    private static final int NUMERO = 12;
    private static final String ID_ATUAL = "acc-1";

    private AccommodationRepository repositorio;
    private ValidateAccommodationRegistered validacao;

    @BeforeEach
    void prepararValidacao() {
        repositorio = Mockito.mock(AccommodationRepository.class);
        validacao = new ValidateAccommodationRegistered(repositorio);
    }

    @Test
    void deveRejeitarCasaComMesmoCepENumeroDeOutraAcomodacao() {
        when(repositorio.existsByZipCodeAndStreetNumberAndIdNot(CEP, NUMERO, ID_ATUAL)).thenReturn(true);
        assertThatThrownBy(() -> validacao.validate(requisicao(AccommodationType.HOUSE), ID_ATUAL))
                .isInstanceOf(ValidateRegisterException.class)
                .hasMessage("HOUSE is already registered!");
    }

    @Test
    void devePermitirCasaQuandoOUnicoRegistroNoEnderecoEAPropriaAcomodacao() {
        when(repositorio.existsByZipCodeAndStreetNumberAndIdNot(CEP, NUMERO, ID_ATUAL)).thenReturn(false);
        assertThatCode(() -> validacao.validate(requisicao(AccommodationType.HOUSE), ID_ATUAL)).doesNotThrowAnyException();
        verify(repositorio).existsByZipCodeAndStreetNumberAndIdNot(CEP, NUMERO, ID_ATUAL);
    }

    @Test
    void naoDeveRevalidarQuandoOEnderecoDaCasaNaoMudou() {
        when(repositorio.findById(ID_ATUAL)).thenReturn(Optional.of(casaExistente(CEP, NUMERO)));
        when(repositorio.existsByZipCodeAndStreetNumberAndIdNot(CEP, NUMERO, ID_ATUAL)).thenReturn(true);
        assertThatCode(() -> validacao.validate(requisicao(AccommodationType.HOUSE), ID_ATUAL)).doesNotThrowAnyException();
    }

    @Test
    void deveValidarQuandoOEnderecoDaCasaMudou() {
        when(repositorio.findById(ID_ATUAL)).thenReturn(Optional.of(casaExistente("outro-cep", NUMERO)));
        when(repositorio.existsByZipCodeAndStreetNumberAndIdNot(CEP, NUMERO, ID_ATUAL)).thenReturn(true);
        assertThatThrownBy(() -> validacao.validate(requisicao(AccommodationType.HOUSE), ID_ATUAL)).isInstanceOf(ValidateRegisterException.class);
    }

    @Test
    void naoDeveConsultarOBancoParaApartamento() {
        assertThatCode(() -> validacao.validate(requisicao(AccommodationType.APARTMENT), ID_ATUAL)).doesNotThrowAnyException();
        verify(repositorio, never()).existsByZipCodeAndStreetNumberAndIdNot(any(), anyInt(), any());
    }

    @Test
    void naoDeveConsultarOBancoQuandoTipoForAusente() {
        assertThatCode(() -> validacao.validate(requisicao(null), ID_ATUAL)).doesNotThrowAnyException();
        verify(repositorio, never()).existsByZipCodeAndStreetNumberAndIdNot(any(), anyInt(), any());
    }

    private Accommodation casaExistente(String cep, int numero) {
        return Accommodation.builder().id(ID_ATUAL).zipCode(cep).streetNumber(numero).type(AccommodationType.HOUSE).build();
    }

    private AccommodationRequestDto requisicao(AccommodationType tipo) {
        return new AccommodationRequestDto("Imovel", null, CEP, "Porto Alegre", "Descricao", null, "RS",
                BigDecimal.TEN, NUMERO, null, tipo, 4, 1, 1, true, false, null);
    }
}
