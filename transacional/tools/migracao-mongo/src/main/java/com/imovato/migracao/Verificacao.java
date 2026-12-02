package com.imovato.migracao;

public record Verificacao(String nome, boolean ok, String detalhe) {

    public static Verificacao de(String nome, boolean ok, String detalhe) {
        return new Verificacao(nome, ok, detalhe);
    }
}
