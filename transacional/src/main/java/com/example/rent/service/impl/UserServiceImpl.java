package com.example.rent.service.impl;

import com.example.rent.config.security.SecurityUtil;
import com.example.rent.dto.UserRequestDto;
import com.example.rent.entities.User;
import com.example.rent.enums.UserStats;
import com.example.rent.exceptions.ResourceNotFoundException;
import com.example.rent.mapper.UserMapper;
import com.example.rent.repository.UserRepository;
import com.example.rent.service.UserService;
import com.example.rent.validations.signup.ValidationsSignup;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String USUARIO_NAO_ENCONTRADO = "Usuário não encontrado.";
    private static final String SEM_PERMISSAO = "Você não tem permissão para acessar esse recurso.";
    private static final ZoneId UTC = ZoneId.of("UTC");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final List<ValidationsSignup> validations;

    @Override
    public Optional<User> findById(String id) {
        return userRepository.findById(id);
    }

    @Override
    public User findByIdOrThrow(String id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(USUARIO_NAO_ENCONTRADO));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userRepository.findUserByEmail(email);
    }

    @Override
    public Page<User> findAll(Pageable paginacao) {
        return userRepository.findAll(paginacao);
    }

    @Override
    @Transactional
    public User register(UserRequestDto dto) {
        validations.forEach(validacao -> validacao.validate(dto));
        return userRepository.save(userMapper.toEntity(dto, passwordEncoder.encode(dto.password())));
    }

    @Override
    @Transactional
    public User update(User usuario, UserRequestDto dto) {
        userMapper.updateFromDto(dto, usuario);
        if (dto.password() != null && !dto.password().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(dto.password()));
        }
        usuario.setLastUpdateDate(LocalDateTime.now(UTC));
        return userRepository.save(usuario);
    }

    @Override
    @Transactional
    public void softDelete(User usuario) {
        usuario.setStats(UserStats.UNAVAILABLE);
        userRepository.save(usuario);
    }

    @Override
    public void isOwnerOrAdmin(User usuario) {
        if (!SecurityUtil.isOwnerOrAdmin(usuario.getId())) {
            throw new AccessDeniedException(SEM_PERMISSAO);
        }
    }
}
