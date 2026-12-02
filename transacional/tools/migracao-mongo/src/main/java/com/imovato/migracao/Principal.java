package com.imovato.migracao;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class Principal {

    static final int SUCESSO = 0;
    static final int FALHA_INESPERADA = 1;
    static final int PROBLEMAS_ENCONTRADOS = 2;
    private static final String USO = "uso: migracao-mongo.jar <migrar [--simular] [--relatorio arquivo] | verificar | restricoes [--aplicar]>";

    public static void main(String[] args) {
        PrintStream saida = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        System.exit(new Principal().executar(args, System.getenv(), saida));
    }

    int executar(String[] args, Map<String, String> ambiente, PrintStream saida) {
        if (args.length == 0) {
            saida.println(USO);
            return FALHA_INESPERADA;
        }
        List<String> opcoes = Arrays.asList(args).subList(1, args.length);
        try (OrigemMongo origem = new OrigemMongo(Configuracao.doAmbiente(ambiente));
             DestinoPostgres destino = DestinoPostgres.abrir(Configuracao.doAmbiente(ambiente))) {
            return despachar(args[0], opcoes, origem, destino, saida);
        } catch (SQLException | IOException | RuntimeException excecao) {
            saida.println("Falha: " + excecao.getMessage());
            return FALHA_INESPERADA;
        }
    }

    private int despachar(String comando, List<String> opcoes, OrigemMongo origem, DestinoPostgres destino, PrintStream saida)
            throws SQLException, IOException {
        return switch (comando) {
            case "migrar" -> migrar(opcoes, origem, destino, saida);
            case "verificar" -> imprimir(new Verificador(origem, destino.conexao()).verificar(), saida);
            case "restricoes" -> restricoes(opcoes, destino, saida);
            default -> {
                saida.println(USO);
                yield FALHA_INESPERADA;
            }
        };
    }

    private int migrar(List<String> opcoes, OrigemMongo origem, DestinoPostgres destino, PrintStream saida)
            throws SQLException, IOException {
        RelatorioMigracao relatorio = new Migrador(origem, destino).executar(opcoes.contains("--simular"));
        int indice = opcoes.indexOf("--relatorio");
        if (indice >= 0 && indice + 1 < opcoes.size()) {
            Files.writeString(Path.of(opcoes.get(indice + 1)), relatorio.paraJson());
        }
        saida.println(relatorio.paraJson());
        return relatorio.temErros() ? PROBLEMAS_ENCONTRADOS : SUCESSO;
    }

    private int restricoes(List<String> opcoes, DestinoPostgres destino, PrintStream saida) throws SQLException {
        AplicadorRestricoes aplicador = new AplicadorRestricoes(destino.conexao());
        int codigo = imprimir(aplicador.verificarPreCondicoes(), saida);
        if (codigo != SUCESSO || !opcoes.contains("--aplicar")) {
            return codigo;
        }
        saida.println(aplicador.aplicar() ? "Restrições NOT NULL aplicadas" : "Restrições não aplicadas");
        return SUCESSO;
    }

    private int imprimir(List<Verificacao> verificacoes, PrintStream saida) {
        verificacoes.forEach(verificacao -> saida.println((verificacao.ok() ? "OK    " : "FALHA ") + verificacao.nome() + " [" + verificacao.detalhe() + "]"));
        return verificacoes.stream().allMatch(Verificacao::ok) ? SUCESSO : PROBLEMAS_ENCONTRADOS;
    }
}
