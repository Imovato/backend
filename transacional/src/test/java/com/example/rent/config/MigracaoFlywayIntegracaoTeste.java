package com.example.rent.config;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class MigracaoFlywayIntegracaoTeste {

    private static final String SCRIPT_BASELINE = "db/migration/V1__baseline.sql";
    private static final String VERSAO_BASELINE = "1";
    private static final String CONSULTA_HISTORICO = "select version, type from flyway_schema_history order by installed_rank";
    private static final String CONSULTA_PRECO = "select price from accommodation where id = 'acc-1'";
    private static final String INSERIR_USUARIO = "insert into users (id, email, user_type) values ('%s', '%s', 'ROLE_GUEST')";

    @Container
    private final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void deveAplicarTodasAsMigracoesEmBancoVazio() throws SQLException {
        migrar(false);
        assertThat(historico()).containsExactly("1:SQL", "2:SQL");
        assertThat(existeColuna("accommodation", "max_occupancy")).isTrue();
        assertThat(existeColuna("accommodation_images", "url")).isTrue();
    }

    @Test
    void deveAplicarSomenteAMigracaoNovaAoAssumirBancoExistenteComoBaseline() throws SQLException {
        criarSchemaAntigoComDados();
        migrar(true);
        assertThat(historico()).containsExactly("1:BASELINE", "2:SQL");
        assertThat(existeColuna("accommodation", "max_occupancy")).isTrue();
    }

    @Test
    void devePreservarRegistrosExistentesEConverterPrecoParaNumericComDuasCasas() throws SQLException {
        criarSchemaAntigoComDados();
        migrar(true);
        assertThat(valor(CONSULTA_PRECO)).isEqualTo("1234.57");
        assertThat(valor("select count(*) from users")).isEqualTo("1");
    }

    @Test
    void deveRejeitarEmailDuplicadoEmUsuarios() throws SQLException {
        migrar(false);
        executar(INSERIR_USUARIO.formatted("u1", "a@x.test"));
        assertThat(falhaAoExecutar(INSERIR_USUARIO.formatted("u2", "a@x.test"))).isTrue();
    }

    private void migrar(boolean baseline) {
        Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .baselineOnMigrate(baseline)
                .baselineVersion(VERSAO_BASELINE)
                .load()
                .migrate();
    }

    private void criarSchemaAntigoComDados() throws SQLException {
        try (Connection conexao = conectar()) {
            ScriptUtils.executeSqlScript(conexao, new ClassPathResource(SCRIPT_BASELINE));
        }
        executar("insert into accommodation (id, guest_capacity, price, status) values ('acc-1', 4, 1234.567, 'AVAILABLE')");
        executar(INSERIR_USUARIO.formatted("u0", "antigo@x.test"));
    }

    private List<String> historico() throws SQLException {
        List<String> linhas = new ArrayList<>();
        try (Connection conexao = conectar(); Statement comando = conexao.createStatement(); ResultSet resultado = comando.executeQuery(CONSULTA_HISTORICO)) {
            while (resultado.next()) {
                linhas.add(resultado.getString("version") + ":" + resultado.getString("type"));
            }
        }
        return linhas;
    }

    private boolean existeColuna(String tabela, String coluna) throws SQLException {
        String consulta = "select count(*) from information_schema.columns where table_name = '" + tabela + "' and column_name = '" + coluna + "'";
        return !"0".equals(valor(consulta));
    }

    private String valor(String consulta) throws SQLException {
        try (Connection conexao = conectar(); Statement comando = conexao.createStatement(); ResultSet resultado = comando.executeQuery(consulta)) {
            resultado.next();
            return resultado.getString(1);
        }
    }

    private void executar(String instrucao) throws SQLException {
        try (Connection conexao = conectar(); Statement comando = conexao.createStatement()) {
            comando.execute(instrucao);
        }
    }

    private boolean falhaAoExecutar(String instrucao) {
        try {
            executar(instrucao);
            return false;
        } catch (SQLException excecao) {
            return true;
        }
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
    }
}
