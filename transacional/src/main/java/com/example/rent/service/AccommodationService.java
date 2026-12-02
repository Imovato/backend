package com.example.rent.service;

import com.example.rent.dto.AccommodationFilterDto;
import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.entities.Accommodation;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

public interface AccommodationService {
    Optional<Accommodation> findAccommodationById(String id);

    void changeStatusForRented(Accommodation accommodation);

    Accommodation create(AccommodationRequestDto dto, List<MultipartFile> images);

    Accommodation update(String id, AccommodationRequestDto dto, List<MultipartFile> images);

    void delete(String id);

    List<Accommodation> findAll();

    List<Accommodation> findByFilters(AccommodationFilterDto filtro);

    Accommodation findByIdOrThrow(String id);
}
