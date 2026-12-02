package com.imovato.migracao;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransformadorUsuarioTeste {

    private static final String HASH = "$2a$10$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234";

    private final TransformadorUsuario transformador = new TransformadorUsuario();

    @Test
    void deveMigrarAdministradorDoSeedSemTipoStatusCpfENomeDerivandoOTipoDosPapeis() {
        Document admin = new Document("_id", "admin-1").append("userName", "root").append("password", HASH)
                .append("email", "admin@x.test").append("roles", List.of(new Document("_id", "r3").append("roleName", "ROLE_ADMINISTRATOR")));
        ResultadoTransformacao<UsuarioDestino> resultado = transformador.transformar(admin);
        assertThat(resultado.valido()).isTrue();
        assertThat(resultado.problemas()).isEmpty();
        UsuarioDestino usuario = resultado.valor();
        assertThat(usuario.id()).isEqualTo("admin-1");
        assertThat(usuario.tipo()).isEqualTo("ROLE_ADMINISTRATOR");
        assertThat(usuario.status()).isEqualTo("AVAILABLE");
        assertThat(usuario.cpf()).isNull();
        assertThat(usuario.nome()).isNull();
        assertThat(usuario.senha()).isEqualTo(HASH);
    }

    @Test
    void devePreservarIdObjectIdComoTextoHashEDatasEmUtc() {
        ObjectId id = new ObjectId();
        Date data = Date.from(java.time.Instant.parse("2025-07-24T10:15:30Z"));
        Document documento = usuarioComum(id).append("creationDate", data).append("lastUpdateDate", data);
        UsuarioDestino usuario = transformador.transformar(documento).valor();
        assertThat(usuario.id()).isEqualTo(id.toHexString());
        assertThat(usuario.senha()).isEqualTo(HASH);
        assertThat(usuario.criadoEm()).isEqualTo(LocalDateTime.of(2025, 7, 24, 10, 15, 30));
        assertThat(usuario.atualizadoEm()).isEqualTo(usuario.criadoEm());
        assertThat(usuario.cpf()).isEqualTo("123.456.789-09");
    }

    @Test
    void devePreferirOCampoTypeAosPapeisEMigrarOStatusInformado() {
        Document documento = usuarioComum(new ObjectId()).append("stats", "UNAVAILABLE")
                .append("roles", List.of(new Document("roleName", "ROLE_HOST")));
        UsuarioDestino usuario = transformador.transformar(documento).valor();
        assertThat(usuario.tipo()).isEqualTo("ROLE_GUEST");
        assertThat(usuario.status()).isEqualTo("UNAVAILABLE");
    }

    @Test
    void deveRejeitarDocumentoSemIdOuSemTipoDerivavel() {
        ResultadoTransformacao<UsuarioDestino> semId = transformador.transformar(new Document("email", "a@x.test"));
        ResultadoTransformacao<UsuarioDestino> semTipo = transformador.transformar(new Document("_id", "u1").append("email", "a@x.test"));
        assertThat(semId.valido()).isFalse();
        assertThat(semTipo.valido()).isFalse();
        assertThat(semTipo.problemas()).extracting(ProblemaMigracao::motivo).contains("tipo de usuário ausente ou desconhecido");
    }

    @Test
    void deveRejeitarTipoEStatusDesconhecidosEDataInvalida() {
        assertThat(transformador.transformar(usuarioComum(new ObjectId()).append("type", "ROLE_ROOT")).valido()).isFalse();
        assertThat(transformador.transformar(usuarioComum(new ObjectId()).append("stats", "BANIDO")).valido()).isFalse();
        assertThat(transformador.transformar(usuarioComum(new ObjectId()).append("creationDate", "ontem")).valido()).isFalse();
    }

    @Test
    void deveMigrarComAvisoQuandoFaltarEmailUsernameOuSenha() {
        Document documento = new Document("_id", "u1").append("type", "ROLE_GUEST");
        ResultadoTransformacao<UsuarioDestino> resultado = transformador.transformar(documento);
        assertThat(resultado.valido()).isTrue();
        assertThat(resultado.problemas()).extracting(ProblemaMigracao::motivo)
                .containsExactlyInAnyOrder("campo ausente: email", "campo ausente: userName", "campo ausente: password");
    }

    @Test
    void deveAvisarQuandoASenhaNaoEstiverNoFormatoBcryptSemRevelarOValor() {
        Document documento = usuarioComum(new ObjectId()).append("password", "senha-em-texto-puro");
        ResultadoTransformacao<UsuarioDestino> resultado = transformador.transformar(documento);
        assertThat(resultado.valido()).isTrue();
        assertThat(resultado.problemas()).extracting(ProblemaMigracao::motivo)
                .anyMatch(motivo -> motivo.contains("formato BCrypt"))
                .noneMatch(motivo -> motivo.contains("senha-em-texto-puro"));
        assertThat(resultado.valor().senha()).isEqualTo("senha-em-texto-puro");
    }

    @Test
    void naoDeveAvisarQuandoASenhaForUmHashBcryptValido() {
        assertThat(transformador.transformar(usuarioComum(new ObjectId())).problemas()).isEmpty();
    }

    @Test
    void deveTratarCpfENomeEmBrancoComoNulos() {
        UsuarioDestino usuario = transformador.transformar(usuarioComum(new ObjectId()).append("cpf", "  ").append("name", "")).valor();
        assertThat(usuario.cpf()).isNull();
        assertThat(usuario.nome()).isNull();
    }

    private Document usuarioComum(ObjectId id) {
        return new Document("_id", id).append("userName", "ana").append("email", "ana@x.test").append("name", "Ana")
                .append("cpf", "123.456.789-09").append("password", HASH).append("type", "ROLE_GUEST");
    }
}
