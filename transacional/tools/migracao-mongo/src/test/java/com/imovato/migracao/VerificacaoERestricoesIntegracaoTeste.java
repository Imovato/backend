package com.imovato.migracao;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static com.imovato.migracao.AmbienteDeTeste.acomodacao;
import static com.imovato.migracao.AmbienteDeTeste.decimal;
import static com.imovato.migracao.AmbienteDeTeste.seedAdmin;
import static com.imovato.migracao.AmbienteDeTeste.usuario;
import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class VerificacaoERestricoesIntegracaoTeste {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    static AmbienteDeTeste ambiente;

    private final ObjectId anfitriao = new ObjectId();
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
    void prepararDados() throws Exception {
        ambiente.limpar();
        ambiente.inserirNoMongo("user", seedAdmin("admin-1", "admin1@x.test"), usuario(anfitriao, "anfitriao@x.test", "anfitriao", "111", "ROLE_HOST"));
        ambiente.inserirNoMongo("accommodation",
                acomodacao(casa, "casa", "2500.00", anfitriao.toHexString(), "HOUSE", "AVAILABLE"),
                acomodacao(apartamento, "apto", decimal("800.50"), anfitriao.toHexString(), "APARTMENT", "UNAVAILABLE"),
                acomodacao(orfa, "orfa", "100.00", "nao-existe", "APARTMENT", "AVAILABLE"));
        migrar();
    }

    @Test
    void deveAprovarTodasAsVerificacoesLogoAposAMigracao() throws Exception {
        List<Verificacao> verificacoes = verificar();
        assertThat(verificacoes).isNotEmpty();
        assertThat(verificacoes).allMatch(Verificacao::ok);
        assertThat(verificacoes).extracting(Verificacao::nome).contains("hashes de senha diferentes", "soma dos precos", "busca equivalente (disponiveis)");
    }

    @Test
    void deveReprovarQuandoUmHashDeSenhaForAlterado() throws Exception {
        ambiente.executar("UPDATE users SET password = 'outro' WHERE id = 'admin-1'");
        assertThat(falhas()).containsExactly("hashes de senha diferentes");
    }

    @Test
    void deveReprovarQuandoUmaAcomodacaoOuUsuarioFaltarNoDestino() throws Exception {
        ambiente.executar("DELETE FROM accommodation_images WHERE accommodation_id = '" + casa.toHexString() + "'");
        ambiente.executar("DELETE FROM accommodation WHERE id = '" + casa.toHexString() + "'");
        ambiente.executar("DELETE FROM accommodation_images");
        ambiente.executar("UPDATE accommodation SET host_id = NULL");
        ambiente.executar("DELETE FROM accommodation");
        ambiente.executar("DELETE FROM users WHERE id = 'admin-1'");
        assertThat(falhas()).contains("usuarios ausentes no destino", "acomodacoes ausentes no destino");
    }

    @Test
    void deveReprovarQuandoASomaDosPrecosDivergir() throws Exception {
        ambiente.executar("UPDATE accommodation SET price = price + 1 WHERE id = '" + casa.toHexString() + "'");
        assertThat(falhas()).containsExactly("soma dos precos");
    }

    @Test
    void deveReprovarQuandoUmAnuncioDesativadoAparecerDisponivelNoDestino() throws Exception {
        ambiente.executar("UPDATE accommodation SET status = 'AVAILABLE' WHERE id = '" + apartamento.toHexString() + "'");
        assertThat(falhas()).containsExactly("busca equivalente (disponiveis)");
    }

    @Test
    void deveAceitarReservaAtivaComoUnicaDiferencaDeDisponibilidade() throws Exception {
        ambiente.executar("UPDATE accommodation SET status = 'BOOKING' WHERE id = '" + casa.toHexString() + "'");
        assertThat(falhas()).isEmpty();
    }

    @Test
    void naoDeveAplicarRestricoesEnquantoHouverColunasNulas() throws Exception {
        AplicadorRestricoes aplicador = new AplicadorRestricoes(ambiente.conexao());
        assertThat(aplicador.verificarPreCondicoes()).filteredOn(verificacao -> !verificacao.ok())
                .extracting(Verificacao::nome).containsExactly("accommodation.host_id sem nulos");
        assertThat(aplicador.aplicar()).isFalse();
        assertThat(ambiente.valor("SELECT is_nullable FROM information_schema.columns WHERE table_name = 'accommodation' AND column_name = 'title'")).isEqualTo("YES");
    }

    @Test
    void deveAplicarRestricoesQuandoOsDadosEstiveremCompletos() throws Exception {
        ambiente.executar("UPDATE accommodation SET host_id = '" + anfitriao.toHexString() + "' WHERE host_id IS NULL");
        try {
            assertThat(new AplicadorRestricoes(ambiente.conexao()).aplicar()).isTrue();
            assertThat(ambiente.valor("SELECT is_nullable FROM information_schema.columns WHERE table_name = 'accommodation' AND column_name = 'host_id'")).isEqualTo("NO");
            assertThat(ambiente.valor("SELECT is_nullable FROM information_schema.columns WHERE table_name = 'users' AND column_name = 'password'")).isEqualTo("NO");
        } finally {
            reverterRestricoes();
        }
    }

    @Test
    void deveExecutarOFluxoCompletoPelaLinhaDeComando(@TempDir Path pasta) throws Exception {
        Path relatorio = pasta.resolve("relatorio.json");
        assertThat(executar("migrar", "--simular", "--relatorio", relatorio.toString())).isEqualTo(Principal.SUCESSO);
        assertThat(Files.readString(relatorio)).contains("\"aplicado\" : false").contains("anfitrioesOrfaos");
        assertThat(executar("migrar")).isEqualTo(Principal.SUCESSO);
        assertThat(executar("verificar")).isEqualTo(Principal.SUCESSO);
        assertThat(executar("restricoes")).isEqualTo(Principal.PROBLEMAS_ENCONTRADOS);
        assertThat(executar("restricoes", "--aplicar")).isEqualTo(Principal.PROBLEMAS_ENCONTRADOS);
        assertThat(executar("comando-desconhecido")).isEqualTo(Principal.FALHA_INESPERADA);
    }

    @Test
    void deveAplicarRestricoesPelaLinhaDeComandoQuandoOsDadosEstiveremCompletos() throws Exception {
        ambiente.executar("UPDATE accommodation SET host_id = '" + anfitriao.toHexString() + "' WHERE host_id IS NULL");
        try {
            assertThat(executar("restricoes", "--aplicar")).isEqualTo(Principal.SUCESSO);
            assertThat(ambiente.valor("SELECT is_nullable FROM information_schema.columns WHERE table_name = 'accommodation' AND column_name = 'title'")).isEqualTo("NO");
        } finally {
            reverterRestricoes();
        }
    }

    @Test
    void deveRetornarCodigoDeProblemasQuandoAOrigemTiverDuplicidade() throws Exception {
        ambiente.inserirNoMongo("user", usuario(new ObjectId(), "anfitriao@x.test", "duplicado", "999", "ROLE_GUEST"));
        assertThat(executar("migrar")).isEqualTo(Principal.PROBLEMAS_ENCONTRADOS);
    }

    private int executar(String... argumentos) {
        return new Principal().executar(argumentos, ambiente.ambiente(), new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
    }

    private void migrar() throws Exception {
        try (OrigemMongo origem = new OrigemMongo(ambiente.configuracao());
             DestinoPostgres destino = DestinoPostgres.abrir(ambiente.configuracao())) {
            new Migrador(origem, destino).executar(false);
        }
    }

    private List<Verificacao> verificar() throws Exception {
        try (OrigemMongo origem = new OrigemMongo(ambiente.configuracao())) {
            return new Verificador(origem, ambiente.conexao()).verificar();
        }
    }

    private List<String> falhas() throws Exception {
        return verificar().stream().filter(verificacao -> !verificacao.ok()).map(Verificacao::nome).toList();
    }

    private void reverterRestricoes() throws SQLException {
        for (String coluna : List.of("title", "description", "price", "type", "city", "state", "host_id")) {
            ambiente.executar("ALTER TABLE accommodation ALTER COLUMN " + coluna + " DROP NOT NULL");
        }
        ambiente.executar("ALTER TABLE users ALTER COLUMN user_name DROP NOT NULL");
        ambiente.executar("ALTER TABLE users ALTER COLUMN password DROP NOT NULL");
    }
}
