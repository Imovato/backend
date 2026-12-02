package com.imovato.migracao;

import org.bson.Document;

import java.util.List;

public interface FonteDeDados {

    List<Document> usuarios();

    List<Document> acomodacoes();
}
