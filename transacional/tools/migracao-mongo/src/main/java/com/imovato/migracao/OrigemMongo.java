package com.imovato.migracao;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

public class OrigemMongo implements FonteDeDados, AutoCloseable {

    private final MongoClient cliente;
    private final MongoDatabase banco;

    public OrigemMongo(Configuracao configuracao) {
        this.cliente = MongoClients.create(configuracao.mongoUri());
        this.banco = cliente.getDatabase(configuracao.mongoBanco());
    }

    @Override
    public List<Document> usuarios() {
        return ler(TransformadorUsuario.COLECAO);
    }

    @Override
    public List<Document> acomodacoes() {
        return ler(TransformadorAcomodacao.COLECAO);
    }

    private List<Document> ler(String colecao) {
        return banco.getCollection(colecao).find().into(new ArrayList<>());
    }

    @Override
    public void close() {
        cliente.close();
    }
}
