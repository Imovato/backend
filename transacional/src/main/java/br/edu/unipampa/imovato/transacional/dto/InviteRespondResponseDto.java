package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.InviteStatus;

public record InviteRespondResponseDto(String inviteId, InviteStatus status) {
}

