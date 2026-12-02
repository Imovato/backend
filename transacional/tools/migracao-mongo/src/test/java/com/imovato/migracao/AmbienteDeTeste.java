package com.imovato.migracao;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.flywaydb.core.Flyway;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import java.util.Map;

final class AmbienteDeTeste {

    static final String BANCO_MONGO = "imovato";
    static final String HASH = "$2a$10$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ01234";
    private static final String MIGRACOES = "filesystem:../../src/main/resources/db/migration";
    private static final String LIMPAR_DESTINO = "TRUNCATE users, accommodation, accommodation_images, booking, guest_booking, booking_invite, rent RESTART IDENTITY CASCADE";

    private final PostgreSQLContainer<?> postgres;
    private final MongoDBContainer mongo;
    private final MongoClient clienteMongo;
    private final Connection conexao;

    AmbienteDeTeste(PostgreSQLContainer<?> postgres, MongoDBContainer mongo) throws SQLException {
        this.postgres = postgres;
        this.mongo = mongo;
        Flyway.configure().dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations(MIGRACOES).load().migrate();
        this.clienteMongo = MongoClients.create(mongo.getConnectionString());
        this.conexao = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
    }

    void limpar() throws SQLException {
        executar(LIMPAR_DESTINO);
        clienteMongo.getDatabase(BANCO_MONGO).drop();
    }

    Configuracao configuracao() {
        return new Configuracao(mongo.getConnectionString(), BANCO_MONGO, postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
    }

    Map<String, String> ambiente() {
        return Map.of("MONGODB_URI", mongo.getConnectionString(), "MONGODB_DB", BANCO_MONGO, "PG_URL", postgres.getJdbcUrl(),
                "PG_USER", postgres.getUsername(), "PG_PASSWORD", postgres.getPassword());
    }

    Connection conexao() {
        return conexao;
    }

    void inserirNoMongo(String colecao, Document... documentos) {
        clienteMongo.getDatabase(BANCO_MONGO).getCollection(colecao).insertMany(List.of(documentos));
    }

    void executar(String sql) throws SQLException {
        try (Statement comando = conexao.createStatement()) {
            comando.execute(sql);
        }
    }

    String valor(String consulta) throws SQLException {
        try (Statement comando = conexao.createStatement(); ResultSet linhas = comando.executeQuery(consulta)) {
            return linhas.next() ? linhas.getString(1) : null;
        }
    }

    long contar(String consulta) throws SQLException {
        return Long.parseLong(valor(consulta));
    }

    void fechar() throws SQLException {
        conexao.close();
        clienteMongo.close();
    }

    static Document seedAdmin(String id, String email) {
        return new Document("_id", id).append("userName", "root-" + id).append("password", HASH).append("email", email)
                .append("roles", List.of(new Document("_id", "r3").append("roleName", "ROLE_ADMINISTRATOR")));
    }

    static Document usuario(ObjectId id, String email, String userName, String cpf, String tipo) {
        Date agora = new Date();
        return new Document("_id", id).append("userName", userName).append("password", HASH).append("cpf", cpf).append("email", email)
                .append("name", "Nome " + userName).append("type", tipo).append("stats", "AVAILABLE")
                .append("creationDate", agora).append("lastUpdateDate", agora);
    }

    static Document acomodacao(ObjectId id, String titulo, Object preco, String anfitriao, String tipo, String status) {
        return new Document("_id", id).append("title", titulo).append("description", "Descricao de " + titulo).append("price", preco)
                .append("imagesUrls", List.of("c.jpg", "a.jpg", "b.jpg")).append("roomCount", 2).append("bathroomCount", 1)
                .append("allowsPets", true).append("allowsChildren", false).append("isSharedHosting", false)
                .append("isAuthorizedAnnouncement", false).append("type", tipo).append("city", "Gramado")
                .append("neighborhood", "Centro").append("streetNumber", 12).append("zipCode", "95670-" + titulo.hashCode())
                .append("address", "Rua A").append("state", "RS").append("imageCount", 0).append("maxOccupancy", 4)
                .append("hostId", anfitriao).append("stats", status);
    }

    static Decimal128 decimal(String valor) {
        return new Decimal128(new BigDecimal(valor));
    }
}
