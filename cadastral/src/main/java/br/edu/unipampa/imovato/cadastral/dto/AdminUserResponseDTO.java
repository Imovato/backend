package br.edu.unipampa.imovato.cadastral.dto;

import br.edu.unipampa.imovato.cadastral.enums.UserStats;
import br.edu.unipampa.imovato.cadastral.enums.UserType;

import java.time.LocalDateTime;

public record AdminUserResponseDTO(
        String id,
        String email,
        String name,
        String userName,
        String cpf,
        UserType type,
        UserStats stats,
        LocalDateTime creationDate,
        LocalDateTime lastUpdateDate
) {}
