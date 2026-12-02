package com.imovato.migracao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class IntegridadeReferencial {

    private static final List<String[]> REFERENCIAS = List.of(
            new String[]{"booking", "accommodation_id", "accommodation"},
            new String[]{"guest_booking", "guest_id", "users"},
            new String[]{"guest_booking", "reservation_id", "booking"},
            new String[]{"booking_invite", "guest_id", "users"},
            new String[]{"booking_invite", "booking_id", "booking"},
            new String[]{"rent", "accommodation_id", "accommodation"},
            new String[]{"accommodation", "host_id", "users"});

    private final Connection conexao;

    public IntegridadeReferencial(Connection conexao) {
        this.conexao = conexao;
    }

    public List<Verificacao> verificar() throws SQLException {
        List<Verificacao> resultados = new ArrayList<>();
        for (String[] referencia : REFERENCIAS) {
            long orfas = contarOrfas(referencia[0], referencia[1], referencia[2]);
            resultados.add(Verificacao.de("referencia " + referencia[0] + "." + referencia[1] + " -> " + referencia[2], orfas == 0, orfas + " órfãs"));
        }
        return resultados;
    }

    private long contarOrfas(String tabela, String coluna, String referenciada) throws SQLException {
        String consulta = "SELECT count(*) FROM %s t LEFT JOIN %s r ON r.id = t.%s WHERE t.%s IS NOT NULL AND r.id IS NULL"
                .formatted(tabela, referenciada, coluna, coluna);
        try (Statement comando = conexao.createStatement(); ResultSet linhas = comando.executeQuery(consulta)) {
            linhas.next();
            return linhas.getLong(1);
        }
    }
}
