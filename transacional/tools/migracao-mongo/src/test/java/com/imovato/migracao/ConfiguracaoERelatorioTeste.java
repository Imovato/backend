package com.imovato.migracao;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfiguracaoERelatorioTeste {

    private static final Map<String, String> AMBIENTE_MINIMO = Map.of("PG_URL", "jdbc:postgresql://localhost/x", "PG_USER", "u", "PG_PASSWORD", "s");

    @Test
    void deveAplicarValoresPadraoDoMongoQuandoNaoInformados() {
        Configuracao configuracao = Configuracao.doAmbiente(AMBIENTE_MINIMO);
        assertThat(configuracao.mongoUri()).isEqualTo("mongodb://localhost:27017");
        assertThat(configuracao.mongoBanco()).isEqualTo("imovato");
        assertThat(configuracao.pgUsuario()).isEqualTo("u");
    }

    @Test
    void deveLerMongoDoAmbienteQuandoInformado() {
        Configuracao configuracao = Configuracao.doAmbiente(Map.of("PG_URL", "u", "PG_USER", "u", "PG_PASSWORD", "s",
                "MONGODB_URI", "mongodb://outro:1", "MONGODB_DB", "copia"));
        assertThat(configuracao.mongoUri()).isEqualTo("mongodb://outro:1");
        assertThat(configuracao.mongoBanco()).isEqualTo("copia");
    }

    @Test
    void deveExigirAsVariaveisDoPostgresNomeandoAAusente() {
        assertThatThrownBy(() -> Configuracao.doAmbiente(Map.of("PG_URL", "u", "PG_USER", "u")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PG_PASSWORD");
        assertThatThrownBy(() -> Configuracao.doAmbiente(Map.of("PG_URL", " ", "PG_USER", "u", "PG_PASSWORD", "s")))
                .hasMessageContaining("PG_URL");
    }

    @Test
    void deveGerarRelatorioJsonComTodasAsSecoesESemValoresSensiveis() {
        RelatorioMigracao relatorio = new RelatorioMigracao();
        relatorio.definirOrigem(3, 2);
        relatorio.definirUsuarios(2, 1);
        relatorio.definirAcomodacoes(1, 1);
        relatorio.divergencias().put("usuario.nome", 1);
        relatorio.anfitrioesOrfaos().add("acc-9");
        relatorio.problemas().add(ProblemaMigracao.aviso("user", "u1", "campo ausente: email"));
        relatorio.marcarAplicado();
        String json = relatorio.paraJson();
        assertThat(json).contains("\"aplicado\" : true", "\"usuarios\" : 3", "\"inseridos\" : 2", "usuario.nome", "acc-9", "campo ausente: email");
        assertThat(relatorio.temErros()).isFalse();
        relatorio.problemas().add(ProblemaMigracao.erro("user", "u2", "tipo"));
        assertThat(relatorio.temErros()).isTrue();
    }

    @Test
    void deveMostrarUsoEFalharSemComando() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int codigo = new Principal().executar(new String[]{}, AMBIENTE_MINIMO, new PrintStream(buffer, true, StandardCharsets.UTF_8));
        assertThat(codigo).isEqualTo(Principal.FALHA_INESPERADA);
        assertThat(buffer.toString(StandardCharsets.UTF_8)).contains("uso:");
    }

    @Test
    void deveFalharComMensagemClaraQuandoFaltarConfiguracao() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int codigo = new Principal().executar(new String[]{"migrar"}, Map.of(), new PrintStream(buffer, true, StandardCharsets.UTF_8));
        assertThat(codigo).isEqualTo(Principal.FALHA_INESPERADA);
        assertThat(buffer.toString(StandardCharsets.UTF_8)).contains("PG_URL");
    }
}
