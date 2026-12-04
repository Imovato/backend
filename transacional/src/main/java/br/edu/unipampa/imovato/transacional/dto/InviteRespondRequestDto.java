package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.InviteStatus;
import jakarta.validation.constraints.NotNull;

public record InviteRespondRequestDto(@NotNull InviteStatus action) {
}

