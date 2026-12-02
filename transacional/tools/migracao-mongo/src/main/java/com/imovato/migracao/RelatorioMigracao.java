package com.imovato.migracao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class RelatorioMigracao {

    private boolean aplicado;
    private int usuariosNaOrigem;
    private int acomodacoesNaOrigem;
    private int usuariosInseridos;
    private int usuariosAtualizados;
    private int acomodacoesInseridas;
    private int acomodacoesAtualizadas;
    private final List<String> usuariosSomenteNoDestino = new ArrayList<>();
    private final List<String> acomodacoesSomenteNoDestino = new ArrayList<>();
    private final List<String> statusMantidosDoDestino = new ArrayList<>();
    private final List<String> anfitrioesOrfaos = new ArrayList<>();
    private final Map<String, Integer> divergencias = new TreeMap<>();
    private final List<ProblemaMigracao> problemas = new ArrayList<>();

    public void definirOrigem(int usuarios, int acomodacoes) {
        this.usuariosNaOrigem = usuarios;
        this.acomodacoesNaOrigem = acomodacoes;
    }

    public void definirUsuarios(int inseridos, int atualizados) {
        this.usuariosInseridos = inseridos;
        this.usuariosAtualizados = atualizados;
    }

    public void definirAcomodacoes(int inseridas, int atualizadas) {
        this.acomodacoesInseridas = inseridas;
        this.acomodacoesAtualizadas = atualizadas;
    }

    public void marcarAplicado() {
        this.aplicado = true;
    }

    public List<String> usuariosSomenteNoDestino() {
        return usuariosSomenteNoDestino;
    }

    public List<String> acomodacoesSomenteNoDestino() {
        return acomodacoesSomenteNoDestino;
    }

    public List<String> statusMantidosDoDestino() {
        return statusMantidosDoDestino;
    }

    public List<String> anfitrioesOrfaos() {
        return anfitrioesOrfaos;
    }

    public Map<String, Integer> divergencias() {
        return divergencias;
    }

    public List<ProblemaMigracao> problemas() {
        return problemas;
    }

    public boolean aplicado() {
        return aplicado;
    }

    public boolean temErros() {
        return problemas.stream().anyMatch(problema -> problema.gravidade() == ProblemaMigracao.Gravidade.ERRO);
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("aplicado", aplicado);
        mapa.put("origem", Map.of("usuarios", usuariosNaOrigem, "acomodacoes", acomodacoesNaOrigem));
        mapa.put("usuarios", Map.of("inseridos", usuariosInseridos, "atualizados", usuariosAtualizados));
        mapa.put("acomodacoes", Map.of("inseridas", acomodacoesInseridas, "atualizadas", acomodacoesAtualizadas));
        mapa.put("divergenciasComAsCopiasDoDestino", divergencias);
        mapa.put("usuariosSomenteNoDestino", usuariosSomenteNoDestino);
        mapa.put("acomodacoesSomenteNoDestino", acomodacoesSomenteNoDestino);
        mapa.put("statusMantidosDoDestino", statusMantidosDoDestino);
        mapa.put("anfitrioesOrfaos", anfitrioesOrfaos);
        mapa.put("problemas", problemas);
        return mapa;
    }

    public String paraJson() {
        try {
            return new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT).writeValueAsString(paraMapa());
        } catch (JsonProcessingException excecao) {
            throw new IllegalStateException("Falha ao gerar o relatório", excecao);
        }
    }
}
