package com.imovato.migracao;

public record UsuarioExistente(String id, String email, String nome, String tipo, String status) {

    public UsuarioDestino comoDestino() {
        return new UsuarioDestino(id, null, email, nome, null, null, tipo, status, null, null);
    }
}
