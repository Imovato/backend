package com.example.rent.validations.signup;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.exceptions.ValidateRegisterException;
import com.example.rent.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Log4j2
@Order(2)
@Component
@RequiredArgsConstructor
public class ValidateUserName implements ValidationsSignup {

    private static final String MENSAGEM = "Username is already taken!";

    private final UserRepository userRepository;

    @Override
    public void validate(UserRequestDto usuario) {
        if (userRepository.existsByUserName(usuario.userName())) {
            log.warn("Username {} já está em uso", usuario.userName());
            throw new ValidateRegisterException(MENSAGEM);
        }
    }
}
