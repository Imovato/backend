package com.example.rent.service.impl;

import com.example.rent.config.security.SecurityUtil;
import com.example.rent.dto.AccommodationFilterDto;
import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.entities.Accommodation;
import com.example.rent.enums.StatusAccommodation;
import com.example.rent.exceptions.ResourceNotFoundException;
import com.example.rent.mapper.AccommodationMapper;
import com.example.rent.repository.AccommodationRepository;
import com.example.rent.repository.specification.AccommodationSpecs;
import com.example.rent.service.AccommodationService;
import com.example.rent.service.ImageService;
import com.example.rent.validations.accommodation.ValidationsRegisterAccommodation;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Log4j2
@Service
@RequiredArgsConstructor
public class AccommodationServiceImpl implements AccommodationService {

    private static final String ORDENACAO_PADRAO = "id";
    private static final String SEM_PERMISSAO = "Você não tem permissão para esta ação.";
    private static final String NAO_ENCONTRADA = "Acomodação não encontrada para o ID fornecido.";
    private static final String NAO_ENCONTRADA_PARA_ATUALIZACAO = "Acomodação não encontrada para o ID fornecido. Atualização não realizada.";
    private static final String NAO_ENCONTRADA_PARA_EXCLUSAO = "Acomodação não encontrada para o ID fornecido. Exclusão não realizada.";
    private static final String ERRO_AO_ATUALIZAR = "Erro ao atualizar a acomodação. Verifique os dados fornecidos.";

    private final AccommodationRepository accommodationRepository;
    private final AccommodationMapper accommodationMapper;
    private final ImageService imageService;
    private final List<ValidationsRegisterAccommodation> validations;

    @Override
    public Optional<Accommodation> findAccommodationById(String id) {
        return accommodationRepository.findById(id);
    }

    @Override
    public void changeStatusForRented(Accommodation accommodation) {
        accommodationRepository.save(accommodation);
    }

    @Override
    @Transactional
    public Accommodation create(AccommodationRequestDto dto, List<MultipartFile> images) {
        String id = UUID.randomUUID().toString();
        validations.forEach(validacao -> validacao.validate(dto, id));
        Accommodation nova = accommodationMapper.toEntity(dto);
        nova.setId(id);
        nova.setHostId(SecurityUtil.getAuthenticatedUserId());
        nova.setStatus(StatusAccommodation.AVAILABLE);
        aplicarImagens(nova, images);
        return accommodationRepository.save(nova);
    }

    @Override
    @Transactional
    public Accommodation update(String id, AccommodationRequestDto dto, List<MultipartFile> images) {
        Accommodation atual = accommodationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(NAO_ENCONTRADA_PARA_ATUALIZACAO));
        validarAutorizacao(atual);
        validations.forEach(validacao -> validacao.validate(dto, id));
        return persistirAtualizacao(atual, dto, images);
    }

    @Override
    @Transactional
    public void delete(String id) {
        Accommodation atual = accommodationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(NAO_ENCONTRADA_PARA_EXCLUSAO));
        validarAutorizacao(atual);
        atual.setStatus(StatusAccommodation.UNAVAILABLE);
        accommodationRepository.save(atual);
    }

    @Override
    public List<Accommodation> findAll() {
        return accommodationRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Accommodation> findByFilters(AccommodationFilterDto filtro) {
        return accommodationRepository.findAll(AccommodationSpecs.from(filtro), Sort.by(ORDENACAO_PADRAO));
    }

    @Override
    public Accommodation findByIdOrThrow(String id) {
        return accommodationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(NAO_ENCONTRADA));
    }

    private Accommodation persistirAtualizacao(Accommodation atual, AccommodationRequestDto dto, List<MultipartFile> images) {
        try {
            accommodationMapper.updateEntity(dto, atual);
            if (images != null && !images.isEmpty()) {
                aplicarImagens(atual, images);
            }
            return accommodationRepository.saveAndFlush(atual);
        } catch (RuntimeException excecao) {
            log.error("Falha ao atualizar a acomodação {}", atual.getId(), excecao);
            throw new IllegalArgumentException(ERRO_AO_ATUALIZAR, excecao);
        }
    }

    private void aplicarImagens(Accommodation acomodacao, List<MultipartFile> images) {
        List<String> urls = images == null || images.isEmpty() ? List.of() : imageService.uploadImages(images);
        acomodacao.setImagesUrls(new ArrayList<>(urls));
        acomodacao.setImageCount(urls.size());
    }

    private void validarAutorizacao(Accommodation acomodacao) {
        String usuarioAutenticado = SecurityUtil.getAuthenticatedUserId();
        if (!SecurityUtil.isAuthenticatedAdmin() && !usuarioAutenticado.equals(acomodacao.getHostId())) {
            throw new SecurityException(SEM_PERMISSAO);
        }
    }
}
