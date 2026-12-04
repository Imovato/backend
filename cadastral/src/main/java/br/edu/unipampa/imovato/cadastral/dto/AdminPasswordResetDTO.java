package br.edu.unipampa.imovato.cadastral.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminPasswordResetDTO(
        @NotBlank @Size(min = 8, max = 128) String password
) {}
