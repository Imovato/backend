package com.imovato.migracao;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class AnalisadorDuplicidade {

    public List<ProblemaMigracao> verificar(Collection<UsuarioDestino> usuarios) {
        List<ProblemaMigracao> problemas = new ArrayList<>();
        problemas.addAll(duplicados("email", usuarios, UsuarioDestino::email));
        problemas.addAll(duplicados("userName", usuarios, UsuarioDestino::userName));
        problemas.addAll(duplicados("cpf", usuarios, UsuarioDestino::cpf));
        return problemas;
    }

    private List<ProblemaMigracao> duplicados(String campo, Collection<UsuarioDestino> usuarios, Function<UsuarioDestino, String> extrator) {
        Map<String, List<String>> idsPorValor = new LinkedHashMap<>();
        for (UsuarioDestino usuario : usuarios) {
            String valor = extrator.apply(usuario);
            if (valor != null) {
                idsPorValor.computeIfAbsent(valor, chave -> new ArrayList<>()).add(usuario.id());
            }
        }
        return idsPorValor.values().stream()
                .filter(ids -> ids.size() > 1)
                .map(ids -> ProblemaMigracao.erro(TransformadorUsuario.COLECAO, ids.get(0), campo + " duplicado entre os usuários " + ids))
                .toList();
    }
}
