package com.imovato.migracao;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AnalisadoresTeste {

    private final AnalisadorDuplicidade duplicidade = new AnalisadorDuplicidade();
    private final AnalisadorDivergencias divergencias = new AnalisadorDivergencias();

    @Test
    void deveApontarEmailUsernameECpfDuplicadosSemRevelarOsValores() {
        List<UsuarioDestino> usuarios = List.of(
                usuario("u1", "a@x.test", "ana", "111"),
                usuario("u2", "a@x.test", "bia", "222"),
                usuario("u3", "c@x.test", "ana", "333"),
                usuario("u4", "d@x.test", "dani", "111"));
        List<ProblemaMigracao> problemas = duplicidade.verificar(usuarios);
        assertThat(problemas).hasSize(3);
        assertThat(problemas).allMatch(problema -> problema.gravidade() == ProblemaMigracao.Gravidade.ERRO);
        assertThat(problemas).extracting(ProblemaMigracao::motivo)
                .anyMatch(motivo -> motivo.startsWith("email duplicado") && motivo.contains("u1") && motivo.contains("u2"))
                .anyMatch(motivo -> motivo.startsWith("userName duplicado") && motivo.contains("u3"))
                .anyMatch(motivo -> motivo.startsWith("cpf duplicado") && motivo.contains("u4"))
                .noneMatch(motivo -> motivo.contains("a@x.test") || motivo.contains("111"));
    }

    @Test
    void deveIgnorarValoresNulosNaVerificacaoDeDuplicidade() {
        List<UsuarioDestino> usuarios = List.of(usuario("u1", "a@x.test", null, null), usuario("u2", "b@x.test", null, null));
        assertThat(duplicidade.verificar(usuarios)).isEmpty();
    }

    @Test
    void deveContarDivergenciasEntreUsuariosDaOrigemEAsCopiasDoDestino() {
        Map<String, UsuarioExistente> existentes = Map.of(
                "u1", new UsuarioExistente("u1", "a@x.test", "Nome Antigo", "ROLE_GUEST", "AVAILABLE"),
                "u2", new UsuarioExistente("u2", "b@x.test", "Bia", "ROLE_GUEST", "AVAILABLE"));
        List<UsuarioDestino> novos = List.of(
                new UsuarioDestino("u1", "ana", "a@x.test", "Ana", "1", "h", "ROLE_HOST", "AVAILABLE", null, null),
                new UsuarioDestino("u2", "bia", "b@x.test", "Bia", "2", "h", "ROLE_GUEST", "AVAILABLE", null, null),
                new UsuarioDestino("u3", "caio", "c@x.test", "Caio", "3", "h", "ROLE_GUEST", "AVAILABLE", null, null));
        Map<String, Integer> contagem = divergencias.usuarios(existentes, novos);
        assertThat(contagem).containsEntry("usuario.nome", 1).containsEntry("usuario.tipo", 1)
                .doesNotContainKeys("usuario.email", "usuario.status");
    }

    @Test
    void deveContarDivergenciasEntreAcomodacoesComparandoPrecoPeloValor() {
        Map<String, AcomodacaoExistente> existentes = Map.of(
                "a1", new AcomodacaoExistente("a1", new BigDecimal("100.00"), "AVAILABLE", 2),
                "a2", new AcomodacaoExistente("a2", new BigDecimal("100.00"), "BOOKING", 2),
                "a3", new AcomodacaoExistente("a3", null, "AVAILABLE", 2));
        List<AcomodacaoDestino> novas = List.of(acomodacao("a1", "100", "AVAILABLE", 2), acomodacao("a2", "150.00", "AVAILABLE", 3), acomodacao("a3", "10", "AVAILABLE", 2));
        Map<String, Integer> contagem = divergencias.acomodacoes(existentes, novas);
        assertThat(contagem).containsEntry("acomodacao.preco", 2).containsEntry("acomodacao.status", 1).containsEntry("acomodacao.capacidade", 1);
    }

    @Test
    void deveIndicarQuandoOStatusPertenceAoDestino() {
        assertThat(new AcomodacaoExistente("a", null, "BOOKING", 1).statusPertenceAoDestino()).isTrue();
        assertThat(new AcomodacaoExistente("a", null, "RENTED", 1).statusPertenceAoDestino()).isTrue();
        assertThat(new AcomodacaoExistente("a", null, "AVAILABLE", 1).statusPertenceAoDestino()).isFalse();
        assertThat(new AcomodacaoExistente("a", null, "UNAVAILABLE", 1).statusPertenceAoDestino()).isFalse();
    }

    private UsuarioDestino usuario(String id, String email, String userName, String cpf) {
        return new UsuarioDestino(id, userName, email, "Nome", cpf, "hash", "ROLE_GUEST", "AVAILABLE", null, null);
    }

    private AcomodacaoDestino acomodacao(String id, String preco, String status, int capacidade) {
        return new AcomodacaoDestino(id, "t", "d", new BigDecimal(preco), status, capacidade, 1, 1, 1, 0, false, false, false, false,
                "HOUSE", "c", "s", "b", "e", "cep", null, List.of());
    }
}
