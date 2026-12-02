package com.imovato.migracao;

import org.bson.Document;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class TransformadorAcomodacao {

    static final String COLECAO = "accommodation";
    private static final Set<String> TIPOS = Set.of("APARTMENT", "HOUSE");
    private static final Set<String> STATUS = Set.of("AVAILABLE", "UNAVAILABLE");
    private static final int CASAS_DECIMAIS = 2;

    public ResultadoTransformacao<AcomodacaoDestino> transformar(Document documento) {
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

    private AcomodacaoDestino converter(Document documento, String id, List<ProblemaMigracao> problemas) {
        String tipo = Campos.texto(documento, "type");
        String status = statusDe(documento);
        validar(id, tipo, status, problemas);
        BigDecimal preco = preco(documento, id, problemas);
        return new AcomodacaoDestino(id, Campos.texto(documento, "title"), Campos.texto(documento, "description"), preco,
                status, Campos.inteiro(documento, "maxOccupancy"), Campos.inteiro(documento, "roomCount"),
                Campos.inteiro(documento, "bathroomCount"), Campos.inteiro(documento, "streetNumber"),
                Campos.inteiro(documento, "imageCount"), Campos.booleano(documento, "allowsPets"),
                Campos.booleano(documento, "allowsChildren"), Campos.booleano(documento, "isSharedHosting", "sharedHosting"),
                Campos.booleano(documento, "isAuthorizedAnnouncement", "authorizedAnnouncement"), tipo,
                Campos.texto(documento, "city"), Campos.texto(documento, "state"), Campos.texto(documento, "neighborhood"),
                Campos.texto(documento, "address"), Campos.texto(documento, "zipCode"), Campos.texto(documento, "hostId"),
                Campos.listaDeTextos(documento, "imagesUrls"));
    }

    private String statusDe(Document documento) {
        String status = Campos.texto(documento, "stats");
        return status == null ? "AVAILABLE" : status;
    }

    private void validar(String id, String tipo, String status, List<ProblemaMigracao> problemas) {
        if (tipo != null && !TIPOS.contains(tipo)) {
            problemas.add(ProblemaMigracao.erro(COLECAO, id, "tipo de acomodação desconhecido"));
        }
        if (tipo == null) {
            problemas.add(ProblemaMigracao.aviso(COLECAO, id, "campo ausente: type"));
        }
        if (!STATUS.contains(status)) {
            problemas.add(ProblemaMigracao.erro(COLECAO, id, "status de acomodação desconhecido"));
        }
    }

    private BigDecimal preco(Document documento, String id, List<ProblemaMigracao> problemas) {
        BigDecimal bruto = Campos.decimal(documento, "price");
        if (bruto == null) {
            problemas.add(ProblemaMigracao.aviso(COLECAO, id, "campo ausente: price"));
            return null;
        }
        BigDecimal arredondado = bruto.setScale(CASAS_DECIMAIS, RoundingMode.HALF_UP);
        if (arredondado.compareTo(bruto) != 0) {
            problemas.add(ProblemaMigracao.aviso(COLECAO, id, "preço arredondado para duas casas"));
        }
        return arredondado;
    }
}
