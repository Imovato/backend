package br.edu.unipampa.imovato.cadastral.dto;

import br.edu.unipampa.imovato.cadastral.enums.UserType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AdminUserUpdateDTO(
        @NotBlank @Email String email,
        @NotBlank String name,
        @NotBlank String userName,
        @NotBlank String cpf,
        @NotNull UserType type
) {}
