package com.imovato.migracao;

import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CamposTeste {

    @Test
    void deveConverterObjectIdParaTextoHexadecimalEPreservarTextoComoEstá() {
        ObjectId objectId = new ObjectId();
        assertThat(Campos.identificador(objectId)).isEqualTo(objectId.toHexString());
        assertThat(Campos.identificador("admin-1")).isEqualTo("admin-1");
        assertThat(Campos.identificador(null)).isNull();
    }

    @Test
    void deveTratarTextoEmBrancoOuAusenteComoNulo() {
        Document documento = new Document("a", "  valor  ").append("b", "   ").append("c", null);
        assertThat(Campos.texto(documento, "a")).isEqualTo("valor");
        assertThat(Campos.texto(documento, "b")).isNull();
        assertThat(Campos.texto(documento, "c")).isNull();
        assertThat(Campos.texto(documento, "inexistente")).isNull();
    }

    @Test
    void deveConverterPrecoDeTodasAsRepresentacoesGravadasPeloMongo() {
        Document documento = new Document("texto", "2500.00").append("decimal", new Decimal128(new BigDecimal("800.50")))
                .append("duplo", 99.9).append("inteiro", 1200).append("longo", 5000L);
        assertThat(Campos.decimal(documento, "texto")).isEqualByComparingTo("2500.00");
        assertThat(Campos.decimal(documento, "decimal")).isEqualByComparingTo("800.50");
        assertThat(Campos.decimal(documento, "duplo")).isEqualByComparingTo("99.9");
        assertThat(Campos.decimal(documento, "inteiro")).isEqualByComparingTo("1200");
        assertThat(Campos.decimal(documento, "longo")).isEqualByComparingTo("5000");
        assertThat(Campos.decimal(documento, "ausente")).isNull();
    }

    @Test
    void deveLancarExcecaoQuandoPrecoNaoForNumerico() {
        assertThatThrownBy(() -> Campos.decimal(new Document("price", "abc"), "price")).isInstanceOf(NumberFormatException.class);
    }

    @Test
    void deveConverterInteirosEBooleanosComChavesAlternativas() {
        Document documento = new Document("n", 4).append("texto", "7").append("sharedHosting", true).append("flag", "true");
        assertThat(Campos.inteiro(documento, "n")).isEqualTo(4);
        assertThat(Campos.inteiro(documento, "texto")).isEqualTo(7);
        assertThat(Campos.inteiro(documento, "ausente")).isZero();
        assertThat(Campos.booleano(documento, "isSharedHosting", "sharedHosting")).isTrue();
        assertThat(Campos.booleano(documento, "flag")).isTrue();
        assertThat(Campos.booleano(documento, "ausente")).isFalse();
    }

    @Test
    void deveConverterDatasEmUtcAPartirDeDateOuTexto() {
        Date data = Date.from(java.time.Instant.parse("2025-07-24T10:15:30Z"));
        Document documento = new Document("data", data).append("texto", "2025-07-24T10:15:30Z").append("semZ", "2025-07-24T10:15:30");
        LocalDateTime esperado = LocalDateTime.of(2025, 7, 24, 10, 15, 30);
        assertThat(Campos.dataUtc(documento, "data")).isEqualTo(esperado);
        assertThat(Campos.dataUtc(documento, "texto")).isEqualTo(esperado);
        assertThat(Campos.dataUtc(documento, "semZ")).isEqualTo(esperado);
        assertThat(Campos.dataUtc(documento, "ausente")).isNull();
    }

    @Test
    void deveManterSomenteTextosNaoVaziosNaListaDeImagens() {
        Document documento = new Document("imagens", java.util.Arrays.asList("a.jpg", "", null, "b.jpg"));
        assertThat(Campos.listaDeTextos(documento, "imagens")).containsExactly("a.jpg", "b.jpg");
        assertThat(Campos.listaDeTextos(documento, "ausente")).isEqualTo(List.of());
    }
}
