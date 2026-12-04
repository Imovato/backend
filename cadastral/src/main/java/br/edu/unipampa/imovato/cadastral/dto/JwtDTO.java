package br.edu.unipampa.imovato.cadastral.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
public class JwtDTO {

    @NotNull
    private final String token;

    @NotNull
    private final String userId;

    private final String type = "Bearer";
}
