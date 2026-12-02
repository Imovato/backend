package com.imovato.migracao;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class AnalisadorDivergencias {

    public Map<String, Integer> usuarios(Map<String, UsuarioExistente> existentes, List<UsuarioDestino> novos) {
        Map<String, Integer> contagem = new TreeMap<>();
        for (UsuarioDestino novo : novos) {
            UsuarioExistente atual = existentes.get(novo.id());
            if (atual != null) {
                contar(contagem, "usuario.email", !Objects.equals(atual.email(), novo.email()));
                contar(contagem, "usuario.nome", !Objects.equals(atual.nome(), novo.nome()));
                contar(contagem, "usuario.tipo", !Objects.equals(atual.tipo(), novo.tipo()));
                contar(contagem, "usuario.status", !Objects.equals(atual.status(), novo.status()));
            }
        }
        return contagem;
    }

    public Map<String, Integer> acomodacoes(Map<String, AcomodacaoExistente> existentes, List<AcomodacaoDestino> novas) {
        Map<String, Integer> contagem = new TreeMap<>();
        for (AcomodacaoDestino nova : novas) {
            AcomodacaoExistente atual = existentes.get(nova.id());
            if (atual != null) {
                contar(contagem, "acomodacao.preco", precoDiferente(atual.preco(), nova.preco()));
                contar(contagem, "acomodacao.status", !Objects.equals(atual.status(), nova.status()));
                contar(contagem, "acomodacao.capacidade", atual.capacidade() != nova.capacidade());
            }
        }
        return contagem;
    }

    private boolean precoDiferente(BigDecimal atual, BigDecimal novo) {
        if (atual == null || novo == null) {
            return atual != novo;
        }
        return atual.compareTo(novo) != 0;
    }

    private void contar(Map<String, Integer> contagem, String chave, boolean diferente) {
        if (diferente) {
            contagem.merge(chave, 1, Integer::sum);
        }
    }
}
