package br.edu.unipampa.imovato.transacional.service;

import br.edu.unipampa.imovato.transacional.dto.InvitePendingResponseDto;
import br.edu.unipampa.imovato.transacional.dto.InviteRespondRequestDto;
import br.edu.unipampa.imovato.transacional.dto.InviteRespondResponseDto;

public interface InviteService {
    InviteRespondResponseDto respondToInvite(Long inviteId, InviteRespondRequestDto request);

    java.util.List<InvitePendingResponseDto> listPendingInvites();
}
