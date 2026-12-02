package com.imovato.migracao;

import java.math.BigDecimal;
import java.util.List;

public record AcomodacaoDestino(
        String id,
        String titulo,
        String descricao,
        BigDecimal preco,
        String status,
        int capacidade,
        int quartos,
        int banheiros,
        int numero,
        int quantidadeImagens,
        boolean aceitaAnimais,
        boolean aceitaCriancas,
        boolean compartilhada,
        boolean anuncioAutorizado,
        String tipo,
        String cidade,
        String estado,
        String bairro,
        String endereco,
        String cep,
        String anfitriaoId,
        List<String> imagens
) {

    public AcomodacaoDestino comStatus(String novoStatus) {
        return new AcomodacaoDestino(id, titulo, descricao, preco, novoStatus, capacidade, quartos, banheiros, numero,
                quantidadeImagens, aceitaAnimais, aceitaCriancas, compartilhada, anuncioAutorizado, tipo, cidade, estado,
                bairro, endereco, cep, anfitriaoId, imagens);
    }

    public AcomodacaoDestino comAnfitriao(String novoAnfitriaoId) {
        return new AcomodacaoDestino(id, titulo, descricao, preco, status, capacidade, quartos, banheiros, numero,
                quantidadeImagens, aceitaAnimais, aceitaCriancas, compartilhada, anuncioAutorizado, tipo, cidade, estado,
                bairro, endereco, cep, novoAnfitriaoId, imagens);
    }
}
