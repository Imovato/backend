package com.imovato.migracao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DestinoPostgres implements AutoCloseable {

    private static final String UPSERT_USUARIO = """
            INSERT INTO users (id, email, name, user_name, cpf, password, user_type, stats, creation_date, last_update_date)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, name = EXCLUDED.name, user_name = EXCLUDED.user_name,
              cpf = EXCLUDED.cpf, password = EXCLUDED.password, user_type = EXCLUDED.user_type, stats = EXCLUDED.stats,
              creation_date = EXCLUDED.creation_date, last_update_date = EXCLUDED.last_update_date""";

    private static final String UPSERT_ACOMODACAO = """
            INSERT INTO accommodation (id, title, description, price, status, max_occupancy, room_count, bathroom_count,
              street_number, image_count, allows_pets, allows_children, is_shared_hosting, is_authorized_announcement,
              type, city, state, neighborhood, address, zip_code, host_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET title = EXCLUDED.title, description = EXCLUDED.description, price = EXCLUDED.price,
              status = EXCLUDED.status, max_occupancy = EXCLUDED.max_occupancy, room_count = EXCLUDED.room_count,
              bathroom_count = EXCLUDED.bathroom_count, street_number = EXCLUDED.street_number, image_count = EXCLUDED.image_count,
              allows_pets = EXCLUDED.allows_pets, allows_children = EXCLUDED.allows_children,
              is_shared_hosting = EXCLUDED.is_shared_hosting, is_authorized_announcement = EXCLUDED.is_authorized_announcement,
              type = EXCLUDED.type, city = EXCLUDED.city, state = EXCLUDED.state, neighborhood = EXCLUDED.neighborhood,
              address = EXCLUDED.address, zip_code = EXCLUDED.zip_code, host_id = EXCLUDED.host_id""";

    private static final String APAGAR_IMAGENS = "DELETE FROM accommodation_images WHERE accommodation_id = ?";
    private static final String INSERIR_IMAGEM = "INSERT INTO accommodation_images (accommodation_id, position, url) VALUES (?, ?, ?)";

    private final Connection conexao;

    public DestinoPostgres(Connection conexao) {
        this.conexao = conexao;
    }

    public static DestinoPostgres abrir(Configuracao configuracao) throws SQLException {
        return new DestinoPostgres(DriverManager.getConnection(configuracao.pgUrl(), configuracao.pgUsuario(), configuracao.pgSenha()));
    }

    public Connection conexao() {
        return conexao;
    }

    public Map<String, UsuarioExistente> usuarios() throws SQLException {
        Map<String, UsuarioExistente> existentes = new LinkedHashMap<>();
        try (Statement comando = conexao.createStatement();
             ResultSet linhas = comando.executeQuery("SELECT id, email, name, user_type, stats FROM users")) {
            while (linhas.next()) {
                existentes.put(linhas.getString(1), new UsuarioExistente(linhas.getString(1), linhas.getString(2),
                        linhas.getString(3), linhas.getString(4), linhas.getString(5)));
            }
        }
        return existentes;
    }

    public Map<String, AcomodacaoExistente> acomodacoes() throws SQLException {
        Map<String, AcomodacaoExistente> existentes = new LinkedHashMap<>();
        try (Statement comando = conexao.createStatement();
             ResultSet linhas = comando.executeQuery("SELECT id, price, status, max_occupancy FROM accommodation")) {
            while (linhas.next()) {
                existentes.put(linhas.getString(1), new AcomodacaoExistente(linhas.getString(1), linhas.getBigDecimal(2),
                        linhas.getString(3), linhas.getInt(4)));
            }
        }
        return existentes;
    }

    public void gravar(List<UsuarioDestino> usuarios, List<AcomodacaoDestino> acomodacoes) throws SQLException {
        boolean autoCommitOriginal = conexao.getAutoCommit();
        conexao.setAutoCommit(false);
        try {
            gravarUsuarios(usuarios);
            gravarAcomodacoes(acomodacoes);
            conexao.commit();
        } catch (SQLException | RuntimeException excecao) {
            conexao.rollback();
            throw excecao;
        } finally {
            conexao.setAutoCommit(autoCommitOriginal);
        }
    }

    private void gravarUsuarios(List<UsuarioDestino> usuarios) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(UPSERT_USUARIO)) {
            for (UsuarioDestino usuario : usuarios) {
                Object[] valores = {usuario.id(), usuario.email(), usuario.nome(), usuario.userName(), usuario.cpf(),
                        usuario.senha(), usuario.tipo(), usuario.status(), usuario.criadoEm(), usuario.atualizadoEm()};
                preencher(comando, valores);
                comando.addBatch();
            }
            comando.executeBatch();
        }
    }

    private void gravarAcomodacoes(List<AcomodacaoDestino> acomodacoes) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(UPSERT_ACOMODACAO)) {
            for (AcomodacaoDestino a : acomodacoes) {
                Object[] valores = {a.id(), a.titulo(), a.descricao(), a.preco(), a.status(), a.capacidade(), a.quartos(),
                        a.banheiros(), a.numero(), a.quantidadeImagens(), a.aceitaAnimais(), a.aceitaCriancas(),
                        a.compartilhada(), a.anuncioAutorizado(), a.tipo(), a.cidade(), a.estado(), a.bairro(),
                        a.endereco(), a.cep(), a.anfitriaoId()};
                preencher(comando, valores);
                comando.addBatch();
            }
            comando.executeBatch();
        }
        for (AcomodacaoDestino acomodacao : acomodacoes) {
            substituirImagens(acomodacao);
        }
    }

    private void substituirImagens(AcomodacaoDestino acomodacao) throws SQLException {
        try (PreparedStatement apagar = conexao.prepareStatement(APAGAR_IMAGENS)) {
            apagar.setString(1, acomodacao.id());
            apagar.executeUpdate();
        }
        try (PreparedStatement inserir = conexao.prepareStatement(INSERIR_IMAGEM)) {
            for (int posicao = 0; posicao < acomodacao.imagens().size(); posicao++) {
                preencher(inserir, new Object[]{acomodacao.id(), posicao, acomodacao.imagens().get(posicao)});
                inserir.addBatch();
            }
            inserir.executeBatch();
        }
    }

    private void preencher(PreparedStatement comando, Object[] valores) throws SQLException {
        for (int indice = 0; indice < valores.length; indice++) {
            comando.setObject(indice + 1, valores[indice]);
        }
    }

    @Override
    public void close() throws SQLException {
        conexao.close();
    }
}
