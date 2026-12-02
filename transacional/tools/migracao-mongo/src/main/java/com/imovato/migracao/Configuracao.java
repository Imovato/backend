package com.imovato.migracao;

import java.util.Map;

public record Configuracao(String mongoUri, String mongoBanco, String pgUrl, String pgUsuario, String pgSenha) {

    private static final String URI_PADRAO = "mongodb://localhost:27017";
    private static final String BANCO_PADRAO = "imovato";

    public static Configuracao doAmbiente(Map<String, String> ambiente) {
        return new Configuracao(
                ambiente.getOrDefault("MONGODB_URI", URI_PADRAO),
                ambiente.getOrDefault("MONGODB_DB", BANCO_PADRAO),
                obrigatoria(ambiente, "PG_URL"),
                obrigatoria(ambiente, "PG_USER"),
                obrigatoria(ambiente, "PG_PASSWORD"));
    }

    private static String obrigatoria(Map<String, String> ambiente, String chave) {
        String valor = ambiente.get(chave);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Variável de ambiente obrigatória ausente: " + chave);
        }
        return valor;
    }
}
