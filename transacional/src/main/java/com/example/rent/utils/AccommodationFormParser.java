package com.example.rent.utils;

import com.example.rent.dto.AccommodationRequestDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

@Component
public class AccommodationFormParser {

    private static final String CAMPO_TIPO = "accommodationType";
    private static final String DADOS_INVALIDOS = "Dados da acomodação inválidos.";

    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public AccommodationRequestDto parse(String dadosJson) {
        try {
            JsonNode no = mapper.readTree(limpar(dadosJson));
            normalizarTipo(no);
            return mapper.treeToValue(no, AccommodationRequestDto.class);
        } catch (JsonProcessingException | IllegalArgumentException excecao) {
            throw new IllegalArgumentException(DADOS_INVALIDOS, excecao);
        }
    }

    private String limpar(String dadosJson) {
        String texto = dadosJson.trim();
        if (texto.startsWith("\"") && texto.endsWith("\"")) {
            texto = texto.substring(1, texto.length() - 1);
        }
        return texto.replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\\\\", "\\");
    }

    private void normalizarTipo(JsonNode no) {
        JsonNode tipo = no.get(CAMPO_TIPO);
        if (tipo != null && !tipo.isNull()) {
            ((ObjectNode) no).put(CAMPO_TIPO, tipo.asText().toUpperCase());
        }
    }
}
