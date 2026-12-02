package com.imovato.migracao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AplicadorRestricoes {

    private static final List<String[]> COLUNAS = List.of(
            new String[]{"accommodation", "title"},
            new String[]{"accommodation", "description"},
            new String[]{"accommodation", "price"},
            new String[]{"accommodation", "type"},
            new String[]{"accommodation", "city"},
            new String[]{"accommodation", "state"},
            new String[]{"accommodation", "host_id"},
            new String[]{"users", "user_name"},
            new String[]{"users", "password"});

    private final Connection conexao;

    public AplicadorRestricoes(Connection conexao) {
        this.conexao = conexao;
    }

    public List<Verificacao> verificarPreCondicoes() throws SQLException {
        List<Verificacao> resultados = new ArrayList<>();
        for (String[] coluna : COLUNAS) {
            long nulos = contarNulos(coluna[0], coluna[1]);
            resultados.add(Verificacao.de(coluna[0] + "." + coluna[1] + " sem nulos", nulos == 0, nulos + " linhas nulas"));
        }
        return resultados;
    }

    public boolean aplicar() throws SQLException {
        if (verificarPreCondicoes().stream().anyMatch(verificacao -> !verificacao.ok())) {
            return false;
        }
        boolean autoCommitOriginal = conexao.getAutoCommit();
        conexao.setAutoCommit(false);
        try (Statement comando = conexao.createStatement()) {
            for (String[] coluna : COLUNAS) {
                comando.execute("ALTER TABLE %s ALTER COLUMN %s SET NOT NULL".formatted(coluna[0], coluna[1]));
            }
            conexao.commit();
            return true;
        } catch (SQLException excecao) {
            conexao.rollback();
            throw excecao;
        } finally {
            conexao.setAutoCommit(autoCommitOriginal);
        }
    }

    private long contarNulos(String tabela, String coluna) throws SQLException {
        try (Statement comando = conexao.createStatement();
             ResultSet linhas = comando.executeQuery("SELECT count(*) FROM %s WHERE %s IS NULL".formatted(tabela, coluna))) {
            linhas.next();
            return linhas.getLong(1);
        }
    }
}
