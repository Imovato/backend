package com.example.rent.resources;

import com.example.rent.entities.Accommodation;
import com.example.rent.enums.AccommodationType;
import com.example.rent.enums.StatusAccommodation;
import com.example.rent.repository.AccommodationRepository;
import com.example.rent.repository.BookingRepository;
import com.example.rent.scheduler.CancelamentoReservaScheduler;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@ActiveProfiles("local")
@AutoConfigureMockMvc
@SpringBootTest
class ReservasIntegracaoTeste {

    private static final String SENHA = "senha-123";
    private static final String USUARIO = "{\"email\":\"%s\",\"name\":\"Hospede %s\",\"userName\":\"%s\",\"cpf\":\"%s\",\"password\":\"senha-123\",\"type\":\"ROLE_GUEST\"}";
    private static final String RESERVA = "{\"accommodationId\":\"%s\",\"guestIds\":[%s],\"rentalMonths\":3}";
    private static final int RODADAS_DE_CONCORRENCIA = 5;

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccommodationRepository accommodationRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ApplicationContext contexto;

    record Hospede(String id, String token) {
    }

    @Test
    void reservaRemoveDaBuscaECancelamentoDevolve() throws Exception {
        String bairro = bairro();
        String idAcomodacao = acomodacao(bairro, false);
        Hospede hospede = hospede();
        assertThat(idsNaBusca(bairro)).containsExactly(idAcomodacao);
        String idReserva = reservar(hospede, idAcomodacao);
        assertThat(idsNaBusca(bairro)).isEmpty();
        mockMvc.perform(com(patch("/bookings/" + idReserva + "/cancel"), hospede.token())).andExpect(status().isOk());
        assertThat(idsNaBusca(bairro)).containsExactly(idAcomodacao);
        assertThat(statusDa(idAcomodacao)).isEqualTo(StatusAccommodation.AVAILABLE);
    }

    @Test
    void cancelarDuasVezesNaoLiberaAcomodacaoReservadaPorOutroHospede() throws Exception {
        String idAcomodacao = acomodacao(bairro(), false);
        Hospede primeiro = hospede();
        String reservaCancelada = reservar(primeiro, idAcomodacao);
        mockMvc.perform(com(patch("/bookings/" + reservaCancelada + "/cancel"), primeiro.token())).andExpect(status().isOk());
        reservar(hospede(), idAcomodacao);
        mockMvc.perform(com(patch("/bookings/" + reservaCancelada + "/cancel"), primeiro.token())).andExpect(status().isOk());
        assertThat(statusDa(idAcomodacao)).isEqualTo(StatusAccommodation.BOOKING);
    }

    @Test
    void duasReservasSimultaneasApenasUmaAceita() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int rodada = 0; rodada < RODADAS_DE_CONCORRENCIA; rodada++) {
                String idAcomodacao = acomodacao(bairro(), false);
                List<Integer> codigos = dispararReservasSimultaneas(executor, idAcomodacao);
                assertThat(codigos).containsExactlyInAnyOrder(201, 409);
                long reservasAtivas = bookingRepository.findAll().stream()
                        .filter(reserva -> reserva.getAccommodation().getId().equals(idAcomodacao)).count();
                assertThat(reservasAtivas).isEqualTo(1);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void fluxoReservarPagarCheckinECancelar() throws Exception {
        String bairro = bairro();
        String idAcomodacao = acomodacao(bairro, false);
        Hospede hospede = hospede();
        String idReserva = reservar(hospede, idAcomodacao);
        mockMvc.perform(com(patch("/bookings/" + idReserva + "/pay/" + hospede.id()), hospede.token())).andExpect(status().isOk());
        mockMvc.perform(com(post("/bookings/checkin/" + idReserva), hospede.token())).andExpect(status().isCreated());
        assertThat(statusDa(idAcomodacao)).isEqualTo(StatusAccommodation.RENTED);
        assertThat(idsNaBusca(bairro)).isEmpty();
        mockMvc.perform(com(patch("/bookings/" + idReserva + "/cancel"), hospede.token())).andExpect(status().isOk());
        assertThat(statusDa(idAcomodacao)).isEqualTo(StatusAccommodation.AVAILABLE);
    }

    @Test
    void reservasDoUsuarioTrazemDetalhesDaAcomodacaoLidosDoProprioBanco() throws Exception {
        String idAcomodacao = acomodacao(bairro(), false);
        Hospede hospede = hospede();
        String idReserva = reservar(hospede, idAcomodacao);
        mockMvc.perform(com(get("/bookings/user/" + hospede.id()), hospede.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookingId").value(Integer.parseInt(idReserva)))
                .andExpect(jsonPath("$[0].accommodationDetails.id").value(idAcomodacao))
                .andExpect(jsonPath("$[0].accommodationDetails.title").value("Casa de reserva"))
                .andExpect(jsonPath("$[0].accommodationDetails.city").value("Gramado"));
    }

    @Test
    void fluxoConviteConvidarListarEResponder() throws Exception {
        String idAcomodacao = acomodacao(bairro(), true);
        Hospede titular = hospede();
        Hospede convidado = hospede();
        String idReserva = reservar(titular, idAcomodacao);
        String corpoConvite = mockMvc.perform(com(post("/bookings/" + idReserva + "/invites"), titular.token())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"guestId\":\"" + convidado.id() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.shareAmount").value(500.0))
                .andReturn().getResponse().getContentAsString();
        String idConvite = JsonPath.read(corpoConvite, "$.inviteId");
        mockMvc.perform(com(get("/invites/pending"), convidado.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].inviteId").value(idConvite))
                .andExpect(jsonPath("$[0].propertyTitle").value("Casa de reserva"))
                .andExpect(jsonPath("$[0].propertyAddress").value("Rua A, 12 - Gramado - RS"))
                .andExpect(jsonPath("$[0].totalParticipants").value(2));
        mockMvc.perform(com(patch("/invites/" + idConvite + "/respond"), convidado.token())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"action\":\"ACCEPTED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"));
        mockMvc.perform(com(get("/invites/pending"), convidado.token())).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void semAcomodacaoOuReservaRetorna404ComMensagemEIndisponivelRetorna409() throws Exception {
        Hospede hospede = hospede();
        mockMvc.perform(com(post("/bookings"), hospede.token()).contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVA.formatted("inexistente", "\"" + hospede.id() + "\"")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("Imóvel não encontrado"));
        mockMvc.perform(com(post("/bookings/999999/invites"), hospede.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guestId\":\"x\"}"))
                .andExpect(status().isNotFound());
        String idAcomodacao = acomodacao(bairro(), false);
        reservar(hospede(), idAcomodacao);
        mockMvc.perform(com(post("/bookings"), hospede.token()).contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVA.formatted(idAcomodacao, "\"" + hospede.id() + "\"")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("O imóvel não está disponível para reserva."));
    }

    @Test
    void acomodacaoDesativadaNaoPodeSerReservada() throws Exception {
        String idAcomodacao = acomodacao(bairro(), false);
        Accommodation acomodacao = accommodationRepository.findById(idAcomodacao).orElseThrow();
        acomodacao.setStatus(StatusAccommodation.UNAVAILABLE);
        accommodationRepository.saveAndFlush(acomodacao);
        Hospede hospede = hospede();
        mockMvc.perform(com(post("/bookings"), hospede.token()).contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVA.formatted(idAcomodacao, "\"" + hospede.id() + "\"")))
                .andExpect(status().isConflict());
    }

    @Test
    void aplicacaoSobeSemRabbitNemMongoNemClienteHttpDoCadastral() {
        assertThatThrownBy(() -> Class.forName("org.springframework.amqp.rabbit.core.RabbitTemplate")).isInstanceOf(ClassNotFoundException.class);
        assertThatThrownBy(() -> Class.forName("org.springframework.data.mongodb.core.MongoTemplate")).isInstanceOf(ClassNotFoundException.class);
        assertThatThrownBy(() -> Class.forName("com.example.rent.client.AccommodationClient")).isInstanceOf(ClassNotFoundException.class);
        assertThat(contexto.getBeanNamesForType(CancelamentoReservaScheduler.class)).hasSize(1);
    }

    private List<Integer> dispararReservasSimultaneas(ExecutorService executor, String idAcomodacao) throws Exception {
        Hospede primeiro = hospede();
        Hospede segundo = hospede();
        CyclicBarrier largada = new CyclicBarrier(2);
        List<Future<Integer>> respostas = new ArrayList<>();
        for (Hospede hospede : List.of(primeiro, segundo)) {
            Callable<Integer> tentativa = () -> {
                largada.await();
                return tentarReservar(hospede, idAcomodacao);
            };
            respostas.add(executor.submit(tentativa));
        }
        List<Integer> codigos = new ArrayList<>();
        for (Future<Integer> resposta : respostas) {
            codigos.add(resposta.get());
        }
        return codigos;
    }

    private int tentarReservar(Hospede hospede, String idAcomodacao) {
        try {
            return mockMvc.perform(com(post("/bookings"), hospede.token()).contentType(MediaType.APPLICATION_JSON)
                    .content(RESERVA.formatted(idAcomodacao, "\"" + hospede.id() + "\""))).andReturn().getResponse().getStatus();
        } catch (Exception excecao) {
            return 500;
        }
    }

    private String reservar(Hospede hospede, String idAcomodacao) throws Exception {
        String corpo = mockMvc.perform(com(post("/bookings"), hospede.token()).contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVA.formatted(idAcomodacao, "\"" + hospede.id() + "\"")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return String.valueOf((Integer) JsonPath.read(corpo, "$.id"));
    }

    private List<String> idsNaBusca(String bairro) throws Exception {
        String corpo = mockMvc.perform(get("/accommodations/search?neighborhood=" + bairro)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$[*].id");
    }

    private StatusAccommodation statusDa(String idAcomodacao) {
        return accommodationRepository.findById(idAcomodacao).orElseThrow().getStatus();
    }

    private String acomodacao(String bairro, boolean compartilhada) {
        Accommodation acomodacao = Accommodation.builder()
                .id(UUID.randomUUID().toString()).title("Casa de reserva").neighborhood(bairro).city("Gramado").state("RS")
                .address("Rua A").streetNumber(12).type(AccommodationType.APARTMENT).price(new BigDecimal("1000.00"))
                .guestCapacity(4).sharedHosting(compartilhada).status(StatusAccommodation.AVAILABLE).build();
        return accommodationRepository.saveAndFlush(acomodacao).getId();
    }

    private String bairro() {
        return "Bairro-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Hospede hospede() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String email = sufixo + "@x.test";
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(USUARIO.formatted(email, sufixo, sufixo, sufixo)))
                .andExpect(status().isCreated());
        String corpo = mockMvc.perform(post("/auth").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, SENHA)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Hospede(JsonPath.read(corpo, "$.userId"), JsonPath.read(corpo, "$.token"));
    }

    private MockHttpServletRequestBuilder com(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token);
    }
}
