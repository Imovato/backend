package com.imovato.migracao;

import java.util.List;

public record ResultadoTransformacao<T>(T valor, List<ProblemaMigracao> problemas) {

    public boolean valido() {
        return valor != null && problemas.stream().noneMatch(problema -> problema.gravidade() == ProblemaMigracao.Gravidade.ERRO);
    }
}
