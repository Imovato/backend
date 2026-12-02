package com.example.rent.validations.signup;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.exceptions.ValidateRegisterException;
import com.example.rent.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Log4j2
@Order(3)
@Component
@RequiredArgsConstructor
public class ValidateEmail implements ValidationsSignup {

    private static final String MENSAGEM = "Email is already registered!";

    private final UserRepository userRepository;

    @Override
    public void validate(UserRequestDto usuario) {
        if (userRepository.existsByEmail(usuario.email())) {
            log.warn("Email {} já está cadastrado", usuario.email());
            throw new ValidateRegisterException(MENSAGEM);
        }
    }
}
