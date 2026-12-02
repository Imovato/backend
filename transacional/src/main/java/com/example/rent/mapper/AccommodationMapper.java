package com.example.rent.mapper;

import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.dto.AccommodationResponseDto;
import com.example.rent.entities.Accommodation;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class AccommodationMapper {

    public Accommodation toEntity(AccommodationRequestDto dto) {
        Accommodation acomodacao = new Accommodation();
        updateEntity(dto, acomodacao);
        return acomodacao;
    }

    public void updateEntity(AccommodationRequestDto dto, Accommodation acomodacao) {
        acomodacao.setTitle(dto.title());
        acomodacao.setAddress(dto.address());
        acomodacao.setPrice(dto.price());
        acomodacao.setDescription(dto.description());
        acomodacao.setCity(dto.city());
        acomodacao.setNeighborhood(dto.neighborhood());
        acomodacao.setState(dto.state());
        acomodacao.setZipCode(dto.codAddress());
        acomodacao.setStreetNumber(dto.streetNumber());
        acomodacao.setType(dto.accommodationType());
        acomodacao.setGuestCapacity(valorOuZero(dto.maxOccupancy()));
        acomodacao.setRoomCount(valorOuZero(dto.roomCount()));
        acomodacao.setBathroomCount(valorOuZero(dto.bathroomCount()));
        acomodacao.setAllowsPets(Boolean.TRUE.equals(dto.allowsPets()));
        acomodacao.setSharedHosting(Boolean.TRUE.equals(dto.isSharedHosting()));
    }

    public AccommodationResponseDto toResponse(Accommodation acomodacao) {
        List<String> imagens = new ArrayList<>(acomodacao.getImagesUrls());
        return new AccommodationResponseDto(
                acomodacao.getId(), acomodacao.getTitle(), acomodacao.getNeighborhood(), acomodacao.getZipCode(),
                acomodacao.getCity(), acomodacao.getDescription(), acomodacao.getAddress(), acomodacao.getState(),
                acomodacao.getPrice(), acomodacao.getStreetNumber(), imagens.size(), acomodacao.getType(),
                acomodacao.getGuestCapacity(), acomodacao.getRoomCount(), acomodacao.getBathroomCount(),
                acomodacao.isAllowsPets(), acomodacao.isSharedHosting(), imagens);
    }

    private int valorOuZero(Integer valor) {
        return valor == null ? 0 : valor;
    }
}
