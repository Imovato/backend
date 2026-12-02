package com.example.rent.resources;

import com.example.rent.entities.Accommodation;
import com.example.rent.enums.AccommodationType;
import com.example.rent.enums.StatusAccommodation;
import com.example.rent.repository.AccommodationRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@ActiveProfiles("local")
@AutoConfigureMockMvc
@SpringBootTest
class BuscaAcomodacoesIntegracaoTeste {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccommodationRepository accommodationRepository;

    private String bairro;
    private String idCasa;
    private String idApto;
    private String idSemPreco;

    @BeforeEach
    void semear() {
        bairro = "Bairro-" + UUID.randomUUID().toString().substring(0, 8);
        idCasa = salvar(bairro, "casa", "Gramado", AccommodationType.HOUSE, "2500.00", 4, true, false, StatusAccommodation.AVAILABLE);
        idApto = salvar(bairro, "apto", "Pelotas", AccommodationType.APARTMENT, "800.00", 2, false, true, StatusAccommodation.AVAILABLE);
        idSemPreco = salvar(bairro, "sempreco", "Canoas", AccommodationType.APARTMENT, null, 2, false, false, StatusAccommodation.AVAILABLE);
        salvar(bairro, "indisponivel", "Gramado", AccommodationType.HOUSE, "100.00", 9, true, true, StatusAccommodation.UNAVAILABLE);
        salvar(bairro, "reservada", "Gramado", AccommodationType.HOUSE, "100.00", 9, true, true, StatusAccommodation.BOOKING);
        salvar(bairro, "alugada", "Gramado", AccommodationType.HOUSE, "100.00", 9, true, true, StatusAccommodation.RENTED);
    }

    @Test
    void deveRetornarSomenteDisponiveisIncluindoAcomodacaoSemPrecoQuandoNaoHaFiltroDePreco() throws Exception {
        assertThat(ids("")).containsExactlyInAnyOrder(idCasa, idApto, idSemPreco);
    }

    @Test
    void deveFiltrarPorPrecoMinimoEMaximoInclusivosExcluindoSemPreco() throws Exception {
        assertThat(ids("&priceMax=1000")).containsExactly(idApto);
        assertThat(ids("&priceMin=2000")).containsExactly(idCasa);
        assertThat(ids("&priceMin=800&priceMax=800")).containsExactly(idApto);
        assertThat(ids("&priceMin=800&priceMax=2500")).containsExactlyInAnyOrder(idApto, idCasa);
    }

    @Test
    void deveUsarParametroPriceComoPrecoMaximo() throws Exception {
        assertThat(ids("&price=1000")).containsExactly(idApto);
        assertThat(ids("&price=5000&priceMax=1000")).containsExactly(idApto);
    }

    @Test
    void deveFiltrarPorTipoAceitandoMinusculasERetornandoVazioParaInvalido() throws Exception {
        assertThat(ids("&accommodationType=house")).containsExactly(idCasa);
        assertThat(ids("&accommodationType=APARTMENT")).containsExactlyInAnyOrder(idApto, idSemPreco);
        assertThat(ids("&accommodationType=xyz")).isEmpty();
    }

    @Test
    void deveFiltrarPorCapacidadeCidadeEBooleanos() throws Exception {
        assertThat(ids("&maxOccupancyMin=3")).containsExactly(idCasa);
        assertThat(ids("&city=Pelotas")).containsExactly(idApto);
        assertThat(ids("&allowsPets=false")).containsExactlyInAnyOrder(idApto, idSemPreco);
        assertThat(ids("&isSharedHosting=true")).containsExactly(idApto);
        assertThat(ids("&allowsChildren=true")).isEmpty();
    }

    @Test
    void deveCombinarTodosOsFiltrosEmConjunto() throws Exception {
        String consulta = "&city=Gramado&state=RS&priceMin=2000&priceMax=3000&accommodationType=house&maxOccupancyMin=4&allowsPets=true&isSharedHosting=false";
        assertThat(ids(consulta)).containsExactly(idCasa);
        assertThat(ids(consulta + "&state=SC")).isEmpty();
    }

    @Test
    void deveOrdenarPorIdEIncluirImagens() throws Exception {
        String corpo = mockMvc.perform(get("/accommodations/search?neighborhood=" + bairro)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<String> retornados = JsonPath.read(corpo, "$[*].id");
        assertThat(retornados).isSorted();
        List<List<String>> imagens = JsonPath.read(corpo, "$[?(@.id=='" + idCasa + "')].imagesUrls");
        assertThat(imagens.get(0)).containsExactly("a.jpg", "b.jpg");
    }

    private List<String> ids(String filtros) throws Exception {
        String corpo = mockMvc.perform(get("/accommodations/search?neighborhood=" + bairro + filtros))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$[*].id");
    }

    private String salvar(String bairro, String titulo, String cidade, AccommodationType tipo, String preco, int capacidade,
                          boolean animais, boolean compartilhada, StatusAccommodation status) {
        Accommodation acomodacao = Accommodation.builder()
                .id(UUID.randomUUID().toString()).title(titulo).neighborhood(bairro).city(cidade).state("RS").type(tipo)
                .price(preco == null ? null : new BigDecimal(preco)).guestCapacity(capacidade).allowsPets(animais)
                .sharedHosting(compartilhada).status(status).imagesUrls(new ArrayList<>(List.of("a.jpg", "b.jpg")))
                .build();
        return accommodationRepository.saveAndFlush(acomodacao).getId();
    }
}
