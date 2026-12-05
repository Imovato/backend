package br.edu.unipampa.imovato.transacional.dto;

import br.edu.unipampa.imovato.transacional.enums.UserStats;
import br.edu.unipampa.imovato.transacional.enums.UserType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserDto(String id, String name, String email, UserType type, UserStats stats, long version) {

}

