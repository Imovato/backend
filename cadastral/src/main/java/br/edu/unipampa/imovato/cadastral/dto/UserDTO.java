package br.edu.unipampa.imovato.cadastral.dto;


import br.edu.unipampa.imovato.cadastral.enums.UserType;
import jakarta.validation.constraints.NotBlank;

public record UserDTO(
        @NotBlank String email,
        @NotBlank String name,
        @NotBlank String userName,
        @NotBlank String cpf,
        @NotBlank String password,
        @NotBlank String role,
        @NotBlank UserType type,
        String phone,
        String address
) {
}