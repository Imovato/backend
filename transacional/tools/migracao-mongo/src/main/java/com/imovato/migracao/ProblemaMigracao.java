package com.imovato.migracao;

public record ProblemaMigracao(String colecao, String id, Gravidade gravidade, String motivo) {

    public enum Gravidade {
        ERRO,
        AVISO
    }

    public static ProblemaMigracao erro(String colecao, String id, String motivo) {
        return new ProblemaMigracao(colecao, id, Gravidade.ERRO, motivo);
    }

    public static ProblemaMigracao aviso(String colecao, String id, String motivo) {
        return new ProblemaMigracao(colecao, id, Gravidade.AVISO, motivo);
    }
}
