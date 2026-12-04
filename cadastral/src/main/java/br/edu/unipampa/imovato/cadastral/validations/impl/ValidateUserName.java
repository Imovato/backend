package br.edu.unipampa.imovato.cadastral.validations.impl;

import br.edu.unipampa.imovato.cadastral.dto.UserDTO;
import br.edu.unipampa.imovato.cadastral.exceptions.ValidateRegisterException;
import br.edu.unipampa.imovato.cadastral.service.UserService;
import br.edu.unipampa.imovato.cadastral.validations.ValidationsSignup;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;

@Log4j2
@Component
public class ValidateUserName implements ValidationsSignup {

    private final UserService userService;

    public ValidateUserName(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void validate(UserDTO userDto) {
        if (userService.existsByUserName(userDto.userName())) {
            log.error("Username {} is already taken!", userDto.userName());
            throw new ValidateRegisterException("Username is already taken!");
        }
    }
}
