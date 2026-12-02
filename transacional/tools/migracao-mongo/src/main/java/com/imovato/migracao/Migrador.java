package com.imovato.migracao;

import org.bson.Document;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public class Migrador {

    private final FonteDeDados origem;
    private final DestinoPostgres destino;
    private final TransformadorUsuario transformadorUsuario = new TransformadorUsuario();
    private final TransformadorAcomodacao transformadorAcomodacao = new TransformadorAcomodacao();
    private final AnalisadorDuplicidade analisadorDuplicidade = new AnalisadorDuplicidade();
    private final AnalisadorDivergencias analisadorDivergencias = new AnalisadorDivergencias();

    public Migrador(FonteDeDados origem, DestinoPostgres destino) {
        this.origem = origem;
        this.destino = destino;
    }

    public RelatorioMigracao executar(boolean simulacao) throws SQLException {
        RelatorioMigracao relatorio = new RelatorioMigracao();
        List<Document> documentosUsuarios = origem.usuarios();
        List<Document> documentosAcomodacoes = origem.acomodacoes();
        relatorio.definirOrigem(documentosUsuarios.size(), documentosAcomodacoes.size());
        List<UsuarioDestino> usuarios = converter(documentosUsuarios, transformadorUsuario::transformar, relatorio);
        List<AcomodacaoDestino> acomodacoes = converter(documentosAcomodacoes, transformadorAcomodacao::transformar, relatorio);
        Map<String, UsuarioExistente> usuariosExistentes = destino.usuarios();
        Map<String, AcomodacaoExistente> acomodacoesExistentes = destino.acomodacoes();
        analisarUsuarios(usuarios, usuariosExistentes, relatorio);
        List<AcomodacaoDestino> prontas = prepararAcomodacoes(acomodacoes, acomodacoesExistentes, idsDeUsuarios(usuarios, usuariosExistentes), relatorio);
        relatorio.divergencias().putAll(analisadorDivergencias.usuarios(usuariosExistentes, usuarios));
        relatorio.divergencias().putAll(analisadorDivergencias.acomodacoes(acomodacoesExistentes, acomodacoes));
        contarInseridosEAtualizados(usuarios, usuariosExistentes, acomodacoes, acomodacoesExistentes, relatorio);
        if (!simulacao && !relatorio.temErros()) {
            destino.gravar(usuarios, prontas);
            relatorio.marcarAplicado();
        }
        return relatorio;
    }

    private <T> List<T> converter(List<Document> documentos, Function<Document, ResultadoTransformacao<T>> transformador, RelatorioMigracao relatorio) {
        List<T> validos = new ArrayList<>();
        for (Document documento : documentos) {
            ResultadoTransformacao<T> resultado = transformador.apply(documento);
            relatorio.problemas().addAll(resultado.problemas());
            if (resultado.valido()) {
                validos.add(resultado.valor());
            }
        }
        return validos;
    }

    private void analisarUsuarios(List<UsuarioDestino> usuarios, Map<String, UsuarioExistente> existentes, RelatorioMigracao relatorio) {
        Set<String> idsDaOrigem = new HashSet<>(usuarios.stream().map(UsuarioDestino::id).toList());
        List<UsuarioDestino> finais = new ArrayList<>(usuarios);
        existentes.values().stream().filter(existente -> !idsDaOrigem.contains(existente.id()))
                .forEach(existente -> finais.add(existente.comoDestino()));
        relatorio.problemas().addAll(analisadorDuplicidade.verificar(finais));
    }

    private Set<String> idsDeUsuarios(List<UsuarioDestino> usuarios, Map<String, UsuarioExistente> existentes) {
        Set<String> ids = new HashSet<>(existentes.keySet());
        usuarios.forEach(usuario -> ids.add(usuario.id()));
        return ids;
    }

    private List<AcomodacaoDestino> prepararAcomodacoes(List<AcomodacaoDestino> acomodacoes, Map<String, AcomodacaoExistente> existentes,
                                                        Set<String> idsDeUsuarios, RelatorioMigracao relatorio) {
        List<AcomodacaoDestino> prontas = new ArrayList<>();
        for (AcomodacaoDestino acomodacao : acomodacoes) {
            AcomodacaoDestino pronta = acomodacao;
            AcomodacaoExistente existente = existentes.get(acomodacao.id());
            if (existente != null && existente.statusPertenceAoDestino() && !existente.status().equals(acomodacao.status())) {
                pronta = pronta.comStatus(existente.status());
                relatorio.statusMantidosDoDestino().add(acomodacao.id());
            }
            if (pronta.anfitriaoId() != null && !idsDeUsuarios.contains(pronta.anfitriaoId())) {
                relatorio.anfitrioesOrfaos().add(acomodacao.id());
                relatorio.problemas().add(ProblemaMigracao.aviso(TransformadorAcomodacao.COLECAO, acomodacao.id(), "anfitrião inexistente, host_id ficará nulo"));
                pronta = pronta.comAnfitriao(null);
            }
            prontas.add(pronta);
        }
        return prontas;
    }

    private void contarInseridosEAtualizados(List<UsuarioDestino> usuarios, Map<String, UsuarioExistente> usuariosExistentes,
                                        List<AcomodacaoDestino> acomodacoes, Map<String, AcomodacaoExistente> acomodacoesExistentes,
                                        RelatorioMigracao relatorio) {
        Set<String> idsUsuarios = new HashSet<>(usuarios.stream().map(UsuarioDestino::id).toList());
        Set<String> idsAcomodacoes = new HashSet<>(acomodacoes.stream().map(AcomodacaoDestino::id).toList());
        long usuariosAtualizados = idsUsuarios.stream().filter(usuariosExistentes::containsKey).count();
        long acomodacoesAtualizadas = idsAcomodacoes.stream().filter(acomodacoesExistentes::containsKey).count();
        relatorio.definirUsuarios(idsUsuarios.size() - (int) usuariosAtualizados, (int) usuariosAtualizados);
        relatorio.definirAcomodacoes(idsAcomodacoes.size() - (int) acomodacoesAtualizadas, (int) acomodacoesAtualizadas);
        usuariosExistentes.keySet().stream().filter(id -> !idsUsuarios.contains(id)).forEach(relatorio.usuariosSomenteNoDestino()::add);
        acomodacoesExistentes.keySet().stream().filter(id -> !idsAcomodacoes.contains(id)).forEach(relatorio.acomodacoesSomenteNoDestino()::add);
    }
}
