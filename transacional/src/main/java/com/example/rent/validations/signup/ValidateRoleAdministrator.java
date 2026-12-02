package com.example.rent.validations.signup;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.enums.UserType;
import com.example.rent.exceptions.ValidateRegisterException;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Log4j2
@Order(1)
@Component
public class ValidateRoleAdministrator implements ValidationsSignup {

    private static final String MENSAGEM = "Não é permitido criar usuários com perfil ADMINISTRATOR.";

    @Override
    public void validate(UserRequestDto usuario) {
        if (usuario.type() == UserType.ROLE_ADMINISTRATOR) {
            log.warn("Tentativa de criar usuário com perfil ADMINISTRATOR bloqueada. Username: {}", usuario.userName());
            throw new ValidateRegisterException(MENSAGEM);
        }
    }
}
