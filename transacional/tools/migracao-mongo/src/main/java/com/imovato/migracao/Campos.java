package com.imovato.migracao;

import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;

final class Campos {

    private Campos() {
    }

    static String identificador(Object valor) {
        if (valor == null) {
            return null;
        }
        return valor instanceof ObjectId objectId ? objectId.toHexString() : valor.toString();
    }

    static String texto(Document documento, String chave) {
        Object valor = documento.get(chave);
        if (valor == null) {
            return null;
        }
        String texto = valor.toString().trim();
        return texto.isEmpty() ? null : texto;
    }

    static int inteiro(Document documento, String chave) {
        Object valor = documento.get(chave);
        if (valor == null) {
            return 0;
        }
        if (valor instanceof Number numero) {
            return numero.intValue();
        }
        return Integer.parseInt(valor.toString().trim());
    }

    static boolean booleano(Document documento, String... chaves) {
        for (String chave : chaves) {
            Object valor = documento.get(chave);
            if (valor instanceof Boolean booleano) {
                return booleano;
            }
            if (valor instanceof String texto) {
                return Boolean.parseBoolean(texto.trim());
            }
        }
        return false;
    }

    static BigDecimal decimal(Document documento, String chave) {
        Object valor = documento.get(chave);
        if (valor == null) {
            return null;
        }
        if (valor instanceof Decimal128 decimal) {
            return decimal.bigDecimalValue();
        }
        if (valor instanceof Number numero) {
            return new BigDecimal(numero.toString());
        }
        return new BigDecimal(valor.toString().trim());
    }

    static LocalDateTime dataUtc(Document documento, String chave) {
        Object valor = documento.get(chave);
        if (valor == null) {
            return null;
        }
        if (valor instanceof Date data) {
            return LocalDateTime.ofInstant(data.toInstant(), ZoneOffset.UTC);
        }
        String texto = valor.toString().trim();
        return LocalDateTime.parse(texto.endsWith("Z") ? texto.substring(0, texto.length() - 1) : texto);
    }

    static List<String> listaDeTextos(Document documento, String chave) {
        Object valor = documento.get(chave);
        if (!(valor instanceof List<?> lista)) {
            return List.of();
        }
        return lista.stream().filter(item -> item != null && !item.toString().isBlank()).map(Object::toString).toList();
    }
}
