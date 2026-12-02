package com.example.rent.repository;

import com.example.rent.entities.Accommodation;
import com.example.rent.entities.User;
import com.example.rent.enums.AccommodationType;
import com.example.rent.enums.StatusAccommodation;
import com.example.rent.enums.UserStats;
import com.example.rent.enums.UserType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
@ActiveProfiles("local")
@SpringBootTest
class MapeamentoJpaIntegracaoTeste {

    private static final String CEP_CASA = "90010-000";
    private static final String CEP_MISTO = "11111-111";
    private static final int NUMERO = 123;

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private AccommodationRepository accommodationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionTemplate transacao;

    @Test
    void deveSalvarAcomodacaoComImagensMantendoAOrdem() {
        accommodationRepository.saveAndFlush(acomodacao("acc-img", AccommodationType.APARTMENT, "00000-000", List.of("c.jpg", "a.jpg", "b.jpg")));
        List<String> imagens = transacao.execute(status -> new ArrayList<>(accommodationRepository.findById("acc-img").orElseThrow().getImagesUrls()));
        assertThat(imagens).containsExactly("c.jpg", "a.jpg", "b.jpg");
    }

    @Test
    void deveGuardarPrecoComDuasCasasECapacidadeNaColunaMaxOccupancy() {
        accommodationRepository.saveAndFlush(acomodacao("acc-preco", AccommodationType.APARTMENT, "33333-333", List.of()));
        Accommodation lida = accommodationRepository.findById("acc-preco").orElseThrow();
        assertThat(lida.getPrice()).isEqualByComparingTo("2500.00");
        assertThat(lida.getGuestCapacity()).isEqualTo(4);
    }

    @Test
    void deveRejeitarDuasCasasComMesmoCepENumero() {
        accommodationRepository.saveAndFlush(acomodacao("casa-1", AccommodationType.HOUSE, CEP_CASA, List.of()));
        Accommodation duplicada = acomodacao("casa-2", AccommodationType.HOUSE, CEP_CASA, List.of());
        assertThatThrownBy(() -> accommodationRepository.saveAndFlush(duplicada)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void devePermitirApartamentoNoMesmoEnderecoDeUmaCasa() {
        accommodationRepository.saveAndFlush(acomodacao("casa-3", AccommodationType.HOUSE, CEP_MISTO, List.of()));
        accommodationRepository.saveAndFlush(acomodacao("apto-3", AccommodationType.APARTMENT, CEP_MISTO, List.of()));
        assertThat(accommodationRepository.existsByZipCodeAndStreetNumber(CEP_MISTO, NUMERO)).isTrue();
    }

    @Test
    void deveBuscarAcomodacaoComLockPessimistaEIgnorarIdInexistente() {
        accommodationRepository.saveAndFlush(acomodacao("acc-lock", AccommodationType.APARTMENT, "22222-222", List.of()));
        assertThat(buscarComLock("acc-lock")).isPresent();
        assertThat(buscarComLock("inexistente")).isEmpty();
    }

    @Test
    void deveConsultarUsuarioPorEmailUsernameECpf() {
        userRepository.saveAndFlush(usuario("usr-1", "ana@x.test", "ana", "123"));
        assertThat(userRepository.findUserByEmail("ana@x.test")).isPresent();
        assertThat(userRepository.existsByUserName("ana")).isTrue();
        assertThat(userRepository.existsByCpf("123")).isTrue();
        assertThat(userRepository.existsByEmail("outra@x.test")).isFalse();
    }

    private Optional<Accommodation> buscarComLock(String id) {
        return transacao.execute(status -> accommodationRepository.findByIdForUpdate(id));
    }

    private Accommodation acomodacao(String id, AccommodationType tipo, String cep, List<String> imagens) {
        return Accommodation.builder()
                .id(id).title("Imovel").description("Descricao longa").price(new BigDecimal("2500.00"))
                .status(StatusAccommodation.AVAILABLE).guestCapacity(4).type(tipo).city("Porto Alegre")
                .state("RS").zipCode(cep).streetNumber(NUMERO).imagesUrls(new ArrayList<>(imagens))
                .build();
    }

    private User usuario(String id, String email, String nome, String cpf) {
        return User.builder()
                .id(id).email(email).userName(nome).cpf(cpf).password("hash")
                .userType(UserType.ROLE_GUEST).stats(UserStats.AVAILABLE)
                .build();
    }
}
