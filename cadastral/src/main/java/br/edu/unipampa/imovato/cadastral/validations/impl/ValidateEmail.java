package br.edu.unipampa.imovato.cadastral.validations.impl;

import br.edu.unipampa.imovato.cadastral.dto.UserDTO;
import br.edu.unipampa.imovato.cadastral.exceptions.ValidateRegisterException;
import br.edu.unipampa.imovato.cadastral.service.UserService;
import br.edu.unipampa.imovato.cadastral.validations.ValidationsSignup;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ValidateEmail implements ValidationsSignup {

    private final UserService userService;

    public ValidateEmail(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void validate(UserDTO userDto) {
        if (userService.existsByEmail(userDto.email())) {
            log.warn("Email {} is already registered!", userDto.email());
            throw new ValidateRegisterException("Email is already registered!");
        }
    }

}
