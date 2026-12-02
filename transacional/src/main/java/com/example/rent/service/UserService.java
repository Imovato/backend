package com.example.rent.service;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface UserService {

    Optional<User> findById(String id);

    User findByIdOrThrow(String id);

    Optional<User> findByEmail(String email);

    Page<User> findAll(Pageable paginacao);

    User register(UserRequestDto dto);

    User update(User usuario, UserRequestDto dto);

    void softDelete(User usuario);

    void isOwnerOrAdmin(User usuario);
}
