package com.imovato.migracao;

import java.time.LocalDateTime;

public record UsuarioDestino(
        String id,
        String userName,
        String email,
        String nome,
        String cpf,
        String senha,
        String tipo,
        String status,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
}
