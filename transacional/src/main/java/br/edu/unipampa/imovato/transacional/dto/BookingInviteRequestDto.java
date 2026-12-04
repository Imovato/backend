package br.edu.unipampa.imovato.transacional.dto;

import jakarta.validation.constraints.NotBlank;

public record BookingInviteRequestDto(@NotBlank String guestId) {
}

