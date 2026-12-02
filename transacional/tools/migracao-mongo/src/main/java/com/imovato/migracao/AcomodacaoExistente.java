package com.imovato.migracao;

import java.math.BigDecimal;

public record AcomodacaoExistente(String id, BigDecimal preco, String status, int capacidade) {

    public boolean statusPertenceAoDestino() {
        return "BOOKING".equals(status) || "RENTED".equals(status);
    }
}
