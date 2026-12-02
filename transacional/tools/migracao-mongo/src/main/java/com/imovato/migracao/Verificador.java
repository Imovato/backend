package com.imovato.migracao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Verificador {

    private final FonteDeDados origem;
    private final Connection conexao;
    private final TransformadorUsuario transformadorUsuario = new TransformadorUsuario();
    private final TransformadorAcomodacao transformadorAcomodacao = new TransformadorAcomodacao();

    public Verificador(FonteDeDados origem, Connection conexao) {
        this.origem = origem;
        this.conexao = conexao;
    }

    public List<Verificacao> verificar() throws SQLException {
        List<UsuarioDestino> usuarios = origem.usuarios().stream().map(transformadorUsuario::transformar)
                .filter(ResultadoTransformacao::valido).map(ResultadoTransformacao::valor).toList();
        List<AcomodacaoDestino> acomodacoes = origem.acomodacoes().stream().map(transformadorAcomodacao::transformar)
                .filter(ResultadoTransformacao::valido).map(ResultadoTransformacao::valor).toList();
        List<Verificacao> resultados = new ArrayList<>();
        resultados.addAll(verificarUsuarios(usuarios));
        resultados.addAll(verificarAcomodacoes(acomodacoes));
        resultados.addAll(new IntegridadeReferencial(conexao).verificar());
        return resultados;
    }

    private List<Verificacao> verificarUsuarios(List<UsuarioDestino> usuarios) throws SQLException {
        Map<String, String[]> destino = consultarUsuarios();
        long ausentes = usuarios.stream().filter(usuario -> !destino.containsKey(usuario.id())).count();
        long senhasDiferentes = usuarios.stream().filter(usuario -> destino.containsKey(usuario.id()))
                .filter(usuario -> !java.util.Objects.equals(usuario.senha(), destino.get(usuario.id())[0])).count();
        long tiposDiferentes = usuarios.stream().filter(usuario -> destino.containsKey(usuario.id()))
                .filter(usuario -> !usuario.tipo().equals(destino.get(usuario.id())[1])).count();
        return List.of(
                Verificacao.de("usuarios ausentes no destino", ausentes == 0, ausentes + " de " + usuarios.size()),
                Verificacao.de("hashes de senha diferentes", senhasDiferentes == 0, senhasDiferentes + " divergências"),
                Verificacao.de("tipos de usuario diferentes", tiposDiferentes == 0, tiposDiferentes + " divergências"));
    }

    private List<Verificacao> verificarAcomodacoes(List<AcomodacaoDestino> acomodacoes) throws SQLException {
        Map<String, String[]> destino = consultarAcomodacoes();
        long ausentes = acomodacoes.stream().filter(acomodacao -> !destino.containsKey(acomodacao.id())).count();
        BigDecimal somaOrigem = acomodacoes.stream().map(AcomodacaoDestino::preco).filter(preco -> preco != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal somaDestino = acomodacoes.stream().filter(acomodacao -> destino.containsKey(acomodacao.id()))
                .map(acomodacao -> destino.get(acomodacao.id())[0]).filter(valor -> valor != null)
                .map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);
        return List.of(
                Verificacao.de("acomodacoes ausentes no destino", ausentes == 0, ausentes + " de " + acomodacoes.size()),
                Verificacao.de("soma dos precos", somaOrigem.compareTo(somaDestino) == 0, "origem " + somaOrigem + ", destino " + somaDestino),
                buscaEquivalente(acomodacoes, destino),
                anfitrioesResolvidos(acomodacoes, destino));
    }

    private Verificacao buscaEquivalente(List<AcomodacaoDestino> acomodacoes, Map<String, String[]> destino) {
        long disponiveisIndevidos = acomodacoes.stream().filter(acomodacao -> destino.containsKey(acomodacao.id()))
                .filter(acomodacao -> "AVAILABLE".equals(destino.get(acomodacao.id())[1]) && !"AVAILABLE".equals(acomodacao.status())).count();
        long reservadasNoDestino = acomodacoes.stream().filter(acomodacao -> destino.containsKey(acomodacao.id()))
                .filter(acomodacao -> "AVAILABLE".equals(acomodacao.status()) && !"AVAILABLE".equals(destino.get(acomodacao.id())[1])).count();
        return Verificacao.de("busca equivalente (disponiveis)", disponiveisIndevidos == 0,
                disponiveisIndevidos + " disponíveis só no destino; " + reservadasNoDestino + " indisponíveis só no destino (reservas ativas)");
    }

    private Verificacao anfitrioesResolvidos(List<AcomodacaoDestino> acomodacoes, Map<String, String[]> destino) throws SQLException {
        Set<String> usuarios = new HashSet<>(consultarUsuarios().keySet());
        long divergentes = acomodacoes.stream().filter(acomodacao -> destino.containsKey(acomodacao.id()))
                .filter(acomodacao -> acomodacao.anfitriaoId() != null && usuarios.contains(acomodacao.anfitriaoId()))
                .filter(acomodacao -> !acomodacao.anfitriaoId().equals(destino.get(acomodacao.id())[2])).count();
        return Verificacao.de("anfitrioes resolvidos", divergentes == 0, divergentes + " divergências");
    }

    private Map<String, String[]> consultarUsuarios() throws SQLException {
        return consultar("SELECT id, password, user_type FROM users");
    }

    private Map<String, String[]> consultarAcomodacoes() throws SQLException {
        return consultar("SELECT id, price::text, status, host_id FROM accommodation");
    }

    private Map<String, String[]> consultar(String consulta) throws SQLException {
        Map<String, String[]> linhasPorId = new HashMap<>();
        try (Statement comando = conexao.createStatement(); ResultSet linhas = comando.executeQuery(consulta)) {
            int colunas = linhas.getMetaData().getColumnCount();
            while (linhas.next()) {
                String[] valores = new String[colunas - 1];
                for (int indice = 2; indice <= colunas; indice++) {
                    valores[indice - 2] = linhas.getString(indice);
                }
                linhasPorId.put(linhas.getString(1), valores);
            }
        }
        return linhasPorId;
    }
}
