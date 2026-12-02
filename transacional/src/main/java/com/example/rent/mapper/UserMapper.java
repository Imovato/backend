package com.example.rent.mapper;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.dto.UserResponseDto;
import com.example.rent.entities.User;
import com.example.rent.enums.UserStats;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Component
public class UserMapper {

    private static final ZoneId UTC = ZoneId.of("UTC");

    public User toEntity(UserRequestDto dto, String senhaCriptografada) {
        LocalDateTime agora = LocalDateTime.now(UTC);
        return User.builder()
                .id(UUID.randomUUID().toString())
                .email(dto.email())
                .name(dto.name())
                .userName(dto.userName())
                .cpf(dto.cpf())
                .password(senhaCriptografada)
                .userType(dto.type())
                .stats(UserStats.AVAILABLE)
                .creationDate(agora)
                .lastUpdateDate(agora)
                .build();
    }

    public void updateFromDto(UserRequestDto dto, User usuario) {
        if (dto.email() != null) {
            usuario.setEmail(dto.email());
        }
        if (dto.name() != null) {
            usuario.setName(dto.name());
        }
        if (dto.userName() != null) {
            usuario.setUserName(dto.userName());
        }
        if (dto.cpf() != null) {
            usuario.setCpf(dto.cpf());
        }
    }

    public UserResponseDto toResponse(User usuario) {
        return new UserResponseDto(usuario.getId(), usuario.getUserName(), usuario.getPassword(), usuario.getCpf(),
                usuario.getEmail(), usuario.getName(), usuario.getUserType(), usuario.getStats(),
                usuario.getCreationDate(), usuario.getLastUpdateDate());
    }
}
