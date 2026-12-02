package com.example.rent.resources;

import com.example.rent.dto.AccommodationResponseDto;
import com.example.rent.dto.AccommodationSearchRequest;
import com.example.rent.entities.Accommodation;
import com.example.rent.mapper.AccommodationMapper;
import com.example.rent.service.AccommodationService;
import com.example.rent.utils.AccommodationFormParser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/accommodations")
@RequiredArgsConstructor
public class AccommodationResource {

    private static final String ROLES_ANFITRIAO = "hasAnyRole('ROLE_ADMINISTRATOR', 'ROLE_HOST')";

    private final AccommodationService accommodationService;
    private final AccommodationMapper accommodationMapper;
    private final AccommodationFormParser formParser;

    @PreAuthorize(ROLES_ANFITRIAO)
    @PostMapping
    @Operation(summary = "Criar uma nova acomodação", description = "Valida e salva uma nova acomodação no sistema.")
    public ResponseEntity<AccommodationResponseDto> save(
            @Parameter(description = "Dados da acomodação em JSON", example = "{\"title\":\"Apartamento ensolarado próximo ao centro\",\"neighborhood\":\"Moinhos de Vento\",\"codAddress\":\"90570-080\",\"city\":\"Porto Alegre\",\"description\":\"Apartamento confortável, com varanda e ótima iluminação natural.\",\"address\":\"Rua Padre Chagas\",\"state\":\"RS\",\"price\":2500.50,\"streetNumber\":123,\"imageQuantity\":2,\"accommodationType\":\"APARTMENT\",\"maxOccupancy\":4,\"roomCount\":2,\"bathroomCount\":1,\"allowsPets\":true,\"isSharedHosting\":false}") @RequestPart("dados") String dadosJson,
            @RequestPart("images") MultipartFile[] images) {
        Accommodation criada = accommodationService.create(formParser.parse(dadosJson), Arrays.asList(images));
        URI local = URI.create("/accommodations/" + criada.getId());
        return ResponseEntity.created(local).body(accommodationMapper.toResponse(criada));
    }

    @PreAuthorize(ROLES_ANFITRIAO)
    @PutMapping("{id}")
    @Operation(summary = "Atualizar acomodação por ID", description = "Atualiza os dados de uma acomodação existente.")
    public ResponseEntity<AccommodationResponseDto> updateAccommodation(
            @PathVariable("id") String id,
            @Parameter(description = "Dados da acomodação em JSON", example = "{\"title\":\"Apartamento ensolarado próximo ao centro\",\"price\":2500.50,\"accommodationType\":\"APARTMENT\",\"maxOccupancy\":4,\"roomCount\":2,\"bathroomCount\":1}") @RequestPart("dados") String dadosJson,
            @RequestPart(value = "images", required = false) MultipartFile[] images) {
        List<MultipartFile> arquivos = images == null ? List.of() : Arrays.asList(images);
        Accommodation atualizada = accommodationService.update(id, formParser.parse(dadosJson), arquivos);
        return ResponseEntity.ok(accommodationMapper.toResponse(atualizada));
    }

    @PreAuthorize(ROLES_ANFITRIAO)
    @DeleteMapping("{id}")
    @Operation(summary = "Deletar acomodação por ID", description = "Desativa uma acomodação existente a partir do seu ID.")
    public ResponseEntity<Void> deleteAccommodation(@PathVariable("id") String id) {
        accommodationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Listar todas as acomodações")
    public ResponseEntity<List<AccommodationResponseDto>> findAll() {
        return ResponseEntity.ok(accommodationService.findAll().stream().map(accommodationMapper::toResponse).toList());
    }

    @GetMapping("/search")
    @Operation(summary = "Buscar acomodações com filtros opcionais",
            description = "Retorna as acomodações disponíveis que atendem aos filtros informados. Todos os parâmetros são opcionais.")
    public ResponseEntity<List<AccommodationResponseDto>> searchWithFilters(AccommodationSearchRequest requisicao) {
        List<AccommodationResponseDto> encontradas = requisicao.toFilter()
                .map(accommodationService::findByFilters)
                .orElse(List.of())
                .stream().map(accommodationMapper::toResponse).toList();
        return ResponseEntity.ok(encontradas);
    }

    @GetMapping("{id}")
    @Operation(summary = "Buscar acomodação por ID")
    public ResponseEntity<AccommodationResponseDto> getById(@PathVariable("id") String id) {
        return ResponseEntity.ok(accommodationMapper.toResponse(accommodationService.findByIdOrThrow(id)));
    }
}
