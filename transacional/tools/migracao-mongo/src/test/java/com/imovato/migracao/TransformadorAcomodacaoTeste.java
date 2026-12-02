package com.imovato.migracao;

import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransformadorAcomodacaoTeste {

    private final TransformadorAcomodacao transformador = new TransformadorAcomodacao();

    @Test
    void deveMigrarTodosOsCamposPreservandoIdDeObjectIdEOrdemDasImagens() {
        ObjectId id = new ObjectId();
        AcomodacaoDestino acomodacao = transformador.transformar(completa(id)).valor();
        assertThat(acomodacao.id()).isEqualTo(id.toHexString());
        assertThat(acomodacao.titulo()).isEqualTo("Casa na serra");
        assertThat(acomodacao.cep()).isEqualTo("95670-000");
        assertThat(acomodacao.numero()).isEqualTo(12);
        assertThat(acomodacao.capacidade()).isEqualTo(4);
        assertThat(acomodacao.tipo()).isEqualTo("HOUSE");
        assertThat(acomodacao.anfitriaoId()).isEqualTo("host-1");
        assertThat(acomodacao.imagens()).containsExactly("c.jpg", "a.jpg", "b.jpg");
        assertThat(acomodacao.aceitaAnimais()).isTrue();
        assertThat(acomodacao.compartilhada()).isTrue();
        assertThat(acomodacao.anuncioAutorizado()).isFalse();
    }

    @Test
    void deveConverterPrecoGravadoComoTextoDecimal128OuNumero() {
        assertThat(precoDe("2500.00")).isEqualByComparingTo("2500.00");
        assertThat(precoDe(new Decimal128(new BigDecimal("800.5")))).isEqualByComparingTo("800.50");
        assertThat(precoDe(99.9)).isEqualByComparingTo("99.90");
        assertThat(precoDe(1200)).isEqualByComparingTo("1200.00");
        assertThat(precoDe("2500.00").scale()).isEqualTo(2);
    }

    @Test
    void deveArredondarPrecoComMaisDeDuasCasasComAviso() {
        ResultadoTransformacao<AcomodacaoDestino> resultado = transformador.transformar(completa(new ObjectId()).append("price", "10.005"));
        assertThat(resultado.valido()).isTrue();
        assertThat(resultado.valor().preco()).isEqualByComparingTo("10.01");
        assertThat(resultado.problemas()).extracting(ProblemaMigracao::motivo).contains("preço arredondado para duas casas");
    }

    @Test
    void deveMigrarComAvisoQuandoFaltarPrecoOuTipo() {
        Document documento = new Document("_id", "acc-1").append("stats", "AVAILABLE");
        ResultadoTransformacao<AcomodacaoDestino> resultado = transformador.transformar(documento);
        assertThat(resultado.valido()).isTrue();
        assertThat(resultado.valor().preco()).isNull();
        assertThat(resultado.problemas()).extracting(ProblemaMigracao::motivo)
                .containsExactlyInAnyOrder("campo ausente: price", "campo ausente: type");
    }

    @Test
    void deveAssumirDisponivelQuandoNaoHouverStatus() {
        assertThat(transformador.transformar(new Document("_id", "acc-1").append("type", "HOUSE")).valor().status()).isEqualTo("AVAILABLE");
    }

    @Test
    void deveAceitarNomesAlternativosDosCamposBooleanos() {
        Document documento = new Document("_id", "acc-1").append("type", "HOUSE").append("sharedHosting", true).append("authorizedAnnouncement", true);
        AcomodacaoDestino acomodacao = transformador.transformar(documento).valor();
        assertThat(acomodacao.compartilhada()).isTrue();
        assertThat(acomodacao.anuncioAutorizado()).isTrue();
    }

    @Test
    void deveRejeitarTipoStatusPrecoEInteiroInvalidos() {
        assertThat(transformador.transformar(completa(new ObjectId()).append("type", "CASTELO")).valido()).isFalse();
        assertThat(transformador.transformar(completa(new ObjectId()).append("stats", "RENTED")).valido()).isFalse();
        assertThat(transformador.transformar(completa(new ObjectId()).append("price", "caro")).valido()).isFalse();
        assertThat(transformador.transformar(completa(new ObjectId()).append("roomCount", "muitos")).valido()).isFalse();
        assertThat(transformador.transformar(new Document("title", "sem id")).valido()).isFalse();
    }

    private BigDecimal precoDe(Object valor) {
        return transformador.transformar(completa(new ObjectId()).append("price", valor)).valor().preco();
    }

    private Document completa(ObjectId id) {
        return new Document("_id", id).append("title", "Casa na serra").append("description", "Descricao").append("price", "2500.00")
                .append("imagesUrls", List.of("c.jpg", "a.jpg", "b.jpg")).append("roomCount", 2).append("bathroomCount", 1)
                .append("allowsPets", true).append("allowsChildren", false).append("isSharedHosting", true)
                .append("isAuthorizedAnnouncement", false).append("type", "HOUSE").append("city", "Gramado")
                .append("neighborhood", "Centro").append("streetNumber", 12).append("zipCode", "95670-000")
                .append("address", "Rua A").append("state", "RS").append("imageCount", 0).append("maxOccupancy", 4)
                .append("hostId", "host-1").append("stats", "AVAILABLE");
    }
}
