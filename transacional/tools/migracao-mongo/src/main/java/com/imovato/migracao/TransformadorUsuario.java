package com.imovato.migracao;

import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class TransformadorUsuario {

    static final String COLECAO = "user";
    private static final Set<String> TIPOS = Set.of("ROLE_HOST", "ROLE_GUEST", "ROLE_ADMINISTRATOR");
    private static final Set<String> STATUS = Set.of("AVAILABLE", "UNAVAILABLE");
    private static final String STATUS_PADRAO = "AVAILABLE";
    private static final Pattern FORMATO_BCRYPT = Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    public ResultadoTransformacao<UsuarioDestino> transformar(Document documento) {
        String id = Campos.identificador(documento.get("_id"));
        List<ProblemaMigracao> problemas = new ArrayList<>();
        if (id == null) {
            problemas.add(ProblemaMigracao.erro(COLECAO, "?", "documento sem _id"));
            return new ResultadoTransformacao<>(null, problemas);
        }
        try {
            return new ResultadoTransformacao<>(converter(documento, id, problemas), problemas);
        } catch (RuntimeException excecao) {
            problemas.add(ProblemaMigracao.erro(COLECAO, id, "valor inválido: " + excecao.getClass().getSimpleName()));
            return new ResultadoTransformacao<>(null, problemas);
        }
    }

    private UsuarioDestino converter(Document documento, String id, List<ProblemaMigracao> problemas) {
        String tipo = tipo(documento);
        String status = valorOuPadrao(Campos.texto(documento, "stats"), STATUS_PADRAO);
        validar(id, tipo, status, problemas);
        avisarAusencias(documento, id, problemas);
        return new UsuarioDestino(id, Campos.texto(documento, "userName"), Campos.texto(documento, "email"),
                Campos.texto(documento, "name"), Campos.texto(documento, "cpf"), Campos.texto(documento, "password"),
                tipo, status, Campos.dataUtc(documento, "creationDate"), Campos.dataUtc(documento, "lastUpdateDate"));
    }

    private String tipo(Document documento) {
        String tipo = Campos.texto(documento, "type");
        if (tipo != null) {
            return tipo;
        }
        return documento.getList("roles", Document.class, List.of()).stream()
                .map(papel -> Campos.texto(papel, "roleName"))
                .filter(nome -> nome != null)
                .findFirst()
                .orElse(null);
    }

    private void validar(String id, String tipo, String status, List<ProblemaMigracao> problemas) {
        if (tipo == null || !TIPOS.contains(tipo)) {
            problemas.add(ProblemaMigracao.erro(COLECAO, id, "tipo de usuário ausente ou desconhecido"));
        }
        if (!STATUS.contains(status)) {
            problemas.add(ProblemaMigracao.erro(COLECAO, id, "status de usuário desconhecido"));
        }
    }

    private void avisarAusencias(Document documento, String id, List<ProblemaMigracao> problemas) {
        for (String campo : List.of("email", "userName", "password")) {
            if (Campos.texto(documento, campo) == null) {
                problemas.add(ProblemaMigracao.aviso(COLECAO, id, "campo ausente: " + campo));
            }
        }
        String senha = Campos.texto(documento, "password");
        if (senha != null && !FORMATO_BCRYPT.matcher(senha).matches()) {
            problemas.add(ProblemaMigracao.aviso(COLECAO, id, "senha não está no formato BCrypt (provavelmente gravada em texto puro); o usuário não consegue autenticar"));
        }
    }

    private String valorOuPadrao(String valor, String padrao) {
        return valor == null ? padrao : valor;
    }
}
