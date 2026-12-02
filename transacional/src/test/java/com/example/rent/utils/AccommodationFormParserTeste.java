package com.example.rent.utils;

import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.enums.AccommodationType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccommodationFormParserTeste {

    private static final String JSON = "{\"title\":\"Casa\",\"codAddress\":\"90010-000\",\"city\":\"Porto Alegre\",\"state\":\"RS\","
            + "\"price\":2500.50,\"streetNumber\":12,\"accommodationType\":\"%s\",\"maxOccupancy\":4,\"isSharedHosting\":true,\"extra\":1}";

    private final AccommodationFormParser parser = new AccommodationFormParser();

    @Test
    void deveConverterTipoDeAcomodacaoParaMaiusculas() {
        AccommodationRequestDto dto = parser.parse(JSON.formatted("house"));
        assertThat(dto.accommodationType()).isEqualTo(AccommodationType.HOUSE);
        assertThat(dto.title()).isEqualTo("Casa");
        assertThat(dto.price()).isEqualByComparingTo(new BigDecimal("2500.50"));
        assertThat(dto.isSharedHosting()).isTrue();
        assertThat(dto.streetNumber()).isEqualTo(12);
    }

    @Test
    void deveTratarJsonEnvolvidoEmAspasComEscapes() {
        String escapado = "\"" + JSON.formatted("APARTMENT").replace("\"", "\\\"") + "\"";
        assertThat(parser.parse(escapado).accommodationType()).isEqualTo(AccommodationType.APARTMENT);
    }

    @Test
    void deveIgnorarCamposDesconhecidos() {
        assertThat(parser.parse(JSON.formatted("HOUSE")).city()).isEqualTo("Porto Alegre");
    }

    @Test
    void deveAceitarTipoAusente() {
        assertThat(parser.parse("{\"title\":\"Sem tipo\"}").accommodationType()).isNull();
    }

    @Test
    void deveLancarExcecaoQuandoJsonForInvalido() {
        assertThatThrownBy(() -> parser.parse("isto nao e json"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Dados da acomodação inválidos.");
    }

    @Test
    void deveLancarExcecaoQuandoTipoForDesconhecido() {
        assertThatThrownBy(() -> parser.parse(JSON.formatted("castelo"))).isInstanceOf(IllegalArgumentException.class);
    }
}
