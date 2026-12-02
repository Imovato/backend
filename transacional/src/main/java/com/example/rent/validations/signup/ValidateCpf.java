package com.example.rent.validations.signup;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.exceptions.ValidateRegisterException;
import com.example.rent.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Log4j2
@Order(4)
@Component
@RequiredArgsConstructor
public class ValidateCpf implements ValidationsSignup {

    private static final String MENSAGEM = "CPF is already registered!";

    private final UserRepository userRepository;

    @Override
    public void validate(UserRequestDto usuario) {
        if (userRepository.existsByCpf(usuario.cpf())) {
            log.warn("Tentativa de cadastro com CPF já registrado, username {}", usuario.userName());
            throw new ValidateRegisterException(MENSAGEM);
        }
    }
}
