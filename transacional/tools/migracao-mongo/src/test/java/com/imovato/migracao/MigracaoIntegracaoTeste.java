package com.imovato.migracao;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.SQLException;

import static com.imovato.migracao.AmbienteDeTeste.HASH;
import static com.imovato.migracao.AmbienteDeTeste.acomodacao;
import static com.imovato.migracao.AmbienteDeTeste.decimal;
import static com.imovato.migracao.AmbienteDeTeste.seedAdmin;
import static com.imovato.migracao.AmbienteDeTeste.usuario;
import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class MigracaoIntegracaoTeste {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    static AmbienteDeTeste ambiente;

    private final ObjectId anfitriao = new ObjectId();
    private final ObjectId hospede = new ObjectId();
    private final ObjectId casa = new ObjectId();
    private final ObjectId apartamento = new ObjectId();
    private final ObjectId orfa = new ObjectId();

    @BeforeAll
    static void prepararAmbiente() throws SQLException {
        ambiente = new AmbienteDeTeste(postgres, mongo);
    }

    @AfterAll
    static void encerrarAmbiente() throws SQLException {
        ambiente.fechar();
    }

    @BeforeEach
    void limparBases() throws SQLException {
        ambiente.limpar();
    }

    @Test
    void deveMigrarUsuariosEAcomodacoesPreservandoIdsHashesPrecoEOrdemDasImagens() throws Exception {
        popularOrigem();
        RelatorioMigracao relatorio = executar(false);
        assertThat(relatorio.aplicado()).isTrue();
        assertThat(relatorio.temErros()).isFalse();
        assertThat(relatorio.paraMapa().get("usuarios")).isEqualTo(java.util.Map.of("inseridos", 4, "atualizados", 0));
        assertThat(relatorio.paraMapa().get("acomodacoes")).isEqualTo(java.util.Map.of("inseridas", 3, "atualizadas", 0));
        assertThat(ambiente.contar("SELECT count(*) FROM users")).isEqualTo(4);
        assertThat(ambiente.valor("SELECT password FROM users WHERE id = 'admin-1'")).isEqualTo(HASH);
        assertThat(ambiente.valor("SELECT user_type FROM users WHERE id = 'admin-1'")).isEqualTo("ROLE_ADMINISTRATOR");
        assertThat(ambiente.valor("SELECT stats FROM users WHERE id = 'admin-1'")).isEqualTo("AVAILABLE");
        assertThat(ambiente.valor("SELECT cpf FROM users WHERE id = 'admin-1'")).isNull();
        assertThat(ambiente.valor("SELECT id FROM users WHERE id = '" + anfitriao.toHexString() + "'")).isEqualTo(anfitriao.toHexString());
        assertThat(ambiente.valor("SELECT price::text FROM accommodation WHERE id = '" + casa.toHexString() + "'")).isEqualTo("2500.00");
        assertThat(ambiente.valor("SELECT price::text FROM accommodation WHERE id = '" + apartamento.toHexString() + "'")).isEqualTo("800.50");
        assertThat(ambiente.valor("SELECT string_agg(url, ',' ORDER BY position) FROM accommodation_images WHERE accommodation_id = '" + casa.toHexString() + "'"))
                .isEqualTo("c.jpg,a.jpg,b.jpg");
        assertThat(ambiente.valor("SELECT host_id FROM accommodation WHERE id = '" + casa.toHexString() + "'")).isEqualTo(anfitriao.toHexString());
        assertThat(ambiente.valor("SELECT status FROM accommodation WHERE id = '" + apartamento.toHexString() + "'")).isEqualTo("UNAVAILABLE");
    }

    @Test
    void deveMigrarAcomodacaoComAnfitriaoInexistenteSemHostIdEReportarOrfa() throws Exception {
        popularOrigem();
        RelatorioMigracao relatorio = executar(false);
        assertThat(relatorio.anfitrioesOrfaos()).containsExactly(orfa.toHexString());
        assertThat(ambiente.valor("SELECT host_id FROM accommodation WHERE id = '" + orfa.toHexString() + "'")).isNull();
        assertThat(relatorio.problemas()).anyMatch(problema -> problema.gravidade() == ProblemaMigracao.Gravidade.AVISO
                && problema.motivo().contains("anfitrião inexistente"));
    }

    @Test
    void deveReconciliarComCopiasExistentesMantendoStatusDeReservaAtivaEReferencias() throws Exception {
        popularOrigem();
        criarCopiasNoDestino();
        RelatorioMigracao relatorio = executar(false);
        assertThat(relatorio.aplicado()).isTrue();
        assertThat(relatorio.divergencias()).containsEntry("usuario.nome", 1).containsEntry("acomodacao.preco", 1)
                .containsEntry("acomodacao.capacidade", 1).containsEntry("acomodacao.status", 1);
        assertThat(relatorio.statusMantidosDoDestino()).containsExactly(casa.toHexString());
        assertThat(relatorio.usuariosSomenteNoDestino()).containsExactly("so-no-destino");
        assertThat(relatorio.acomodacoesSomenteNoDestino()).containsExactly("acc-so-no-destino");
        assertThat(ambiente.valor("SELECT status FROM accommodation WHERE id = '" + casa.toHexString() + "'")).isEqualTo("BOOKING");
        assertThat(ambiente.valor("SELECT price::text FROM accommodation WHERE id = '" + casa.toHexString() + "'")).isEqualTo("2500.00");
        assertThat(ambiente.valor("SELECT name FROM users WHERE id = '" + hospede.toHexString() + "'")).isEqualTo("Nome hospede");
        assertThat(ambiente.contar("SELECT count(*) FROM booking WHERE accommodation_id = '" + casa.toHexString() + "'")).isEqualTo(1);
        assertThat(ambiente.contar("SELECT count(*) FROM guest_booking WHERE guest_id = '" + hospede.toHexString() + "'")).isEqualTo(1);
        assertThat(ambiente.contar("SELECT count(*) FROM users WHERE id = 'so-no-destino'")).isEqualTo(1);
    }

    @Test
    void deveSerIdempotenteAoExecutarDuasVezes() throws Exception {
        popularOrigem();
        executar(false);
        String antes = ambiente.valor("SELECT md5(string_agg(id || coalesce(password,'') || coalesce(email,''), ',' ORDER BY id)) FROM users");
        RelatorioMigracao segundo = executar(false);
        assertThat(segundo.aplicado()).isTrue();
        assertThat(segundo.paraMapa().get("usuarios")).isEqualTo(java.util.Map.of("inseridos", 0, "atualizados", 4));
        assertThat(segundo.paraMapa().get("acomodacoes")).isEqualTo(java.util.Map.of("inseridas", 0, "atualizadas", 3));
        assertThat(ambiente.contar("SELECT count(*) FROM users")).isEqualTo(4);
        assertThat(ambiente.contar("SELECT count(*) FROM accommodation_images")).isEqualTo(9);
        assertThat(ambiente.valor("SELECT md5(string_agg(id || coalesce(password,'') || coalesce(email,''), ',' ORDER BY id)) FROM users")).isEqualTo(antes);
    }

    @Test
    void naoDeveGravarNadaNaSimulacao() throws Exception {
        popularOrigem();
        RelatorioMigracao relatorio = executar(true);
        assertThat(relatorio.aplicado()).isFalse();
        assertThat(relatorio.paraMapa().get("usuarios")).isEqualTo(java.util.Map.of("inseridos", 4, "atualizados", 0));
        assertThat(ambiente.contar("SELECT count(*) FROM users")).isZero();
        assertThat(ambiente.contar("SELECT count(*) FROM accommodation")).isZero();
    }

    @Test
    void deveAbortarSemGravarQuandoHouverEmailDuplicadoNaOrigem() throws Exception {
        ambiente.inserirNoMongo("user", usuario(new ObjectId(), "igual@x.test", "u1", "111", "ROLE_GUEST"), usuario(new ObjectId(), "igual@x.test", "u2", "222", "ROLE_GUEST"));
        RelatorioMigracao relatorio = executar(false);
        assertThat(relatorio.aplicado()).isFalse();
        assertThat(relatorio.temErros()).isTrue();
        assertThat(relatorio.problemas()).anyMatch(problema -> problema.motivo().startsWith("email duplicado"));
        assertThat(ambiente.contar("SELECT count(*) FROM users")).isZero();
    }

    @Test
    void deveAbortarQuandoEmailDaOrigemColidirComUsuarioQueExisteSoNoDestino() throws Exception {
        ambiente.executar("INSERT INTO users (id, email, user_type) VALUES ('so-no-destino', 'colisao@x.test', 'ROLE_GUEST')");
        ambiente.inserirNoMongo("user", usuario(new ObjectId(), "colisao@x.test", "novo", "333", "ROLE_GUEST"));
        RelatorioMigracao relatorio = executar(false);
        assertThat(relatorio.aplicado()).isFalse();
        assertThat(relatorio.problemas()).anyMatch(problema -> problema.motivo().startsWith("email duplicado"));
        assertThat(ambiente.contar("SELECT count(*) FROM users")).isEqualTo(1);
    }

    @Test
    void deveDesfazerTudoQuandoAGravacaoFalharNoMeioDaTransacao() throws Exception {
        ambiente.inserirNoMongo("user", usuario(anfitriao, "a@x.test", "anfitriao", "111", "ROLE_HOST"));
        ambiente.inserirNoMongo("accommodation", acomodacao(casa, "casa", "10.00", anfitriao.toHexString(), "HOUSE", "AVAILABLE").append("zipCode", "x".repeat(300)));
        org.junit.jupiter.api.Assertions.assertThrows(SQLException.class, () -> executar(false));
        assertThat(ambiente.contar("SELECT count(*) FROM users")).isZero();
        assertThat(ambiente.contar("SELECT count(*) FROM accommodation")).isZero();
    }

    @Test
    void naoDeveEscreverNoMongo() throws Exception {
        popularOrigem();
        executar(false);
        try (OrigemMongo origem = new OrigemMongo(ambiente.configuracao())) {
            assertThat(origem.usuarios()).hasSize(4);
            assertThat(origem.acomodacoes()).hasSize(3);
        }
    }

    private RelatorioMigracao executar(boolean simulacao) throws Exception {
        try (OrigemMongo origem = new OrigemMongo(ambiente.configuracao());
             DestinoPostgres destino = DestinoPostgres.abrir(ambiente.configuracao())) {
            return new Migrador(origem, destino).executar(simulacao);
        }
    }

    private void popularOrigem() {
        ambiente.inserirNoMongo("user",
                seedAdmin("admin-1", "admin1@x.test"),
                seedAdmin("admin-2", "admin2@x.test"),
                usuario(anfitriao, "anfitriao@x.test", "anfitriao", "111", "ROLE_HOST"),
                usuario(hospede, "hospede@x.test", "hospede", "222", "ROLE_GUEST"));
        ambiente.inserirNoMongo("accommodation",
                acomodacao(casa, "casa", "2500.00", anfitriao.toHexString(), "HOUSE", "AVAILABLE"),
                acomodacao(apartamento, "apto", decimal("800.50"), anfitriao.toHexString(), "APARTMENT", "UNAVAILABLE"),
                acomodacao(orfa, "orfa", 100.0, "anfitriao-que-nao-existe", "APARTMENT", "AVAILABLE"));
    }

    private void criarCopiasNoDestino() throws SQLException {
        ambiente.executar("INSERT INTO users (id, email, name, user_type, stats) VALUES ('" + hospede.toHexString() + "', 'copia@x.test', 'Nome da copia', 'ROLE_GUEST', 'AVAILABLE')");
        ambiente.executar("INSERT INTO users (id, email, user_type, stats) VALUES ('so-no-destino', 'so@x.test', 'ROLE_GUEST', 'AVAILABLE')");
        ambiente.executar("INSERT INTO accommodation (id, max_occupancy, price, status) VALUES ('" + casa.toHexString() + "', 1, 999.9, 'BOOKING')");
        ambiente.executar("INSERT INTO accommodation (id, max_occupancy, price, status) VALUES ('acc-so-no-destino', 2, 50, 'AVAILABLE')");
        ambiente.executar("INSERT INTO booking (accommodation_id, status_reservation) VALUES ('" + casa.toHexString() + "', 'WAITING_PAYMENT')");
        ambiente.executar("INSERT INTO guest_booking (guest_id, reservation_id, is_paid) SELECT '" + hospede.toHexString() + "', id, false FROM booking");
    }
}
