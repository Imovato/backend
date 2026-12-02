package com.example.rent.validations.signup;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.enums.UserType;
import com.example.rent.exceptions.ValidateRegisterException;
import com.example.rent.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ValidacoesDeCadastroTeste {

    private static final String EMAIL = "cooper@example.com";
    private static final String USERNAME = "cooper";
    private static final String CPF = "123.456.789-00";

    private UserRepository userRepository;

    @BeforeEach
    void prepararRepositorio() {
        userRepository = Mockito.mock(UserRepository.class);
    }

    @Test
    void deveLancarExcecaoQuandoEmailJaCadastrado() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);
        assertThatThrownBy(() -> new ValidateEmail(userRepository).validate(usuario(UserType.ROLE_GUEST)))
                .isInstanceOf(ValidateRegisterException.class)
                .hasMessage("Email is already registered!");
    }

    @Test
    void naoDeveLancarExcecaoQuandoEmailLivre() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        assertThatCode(() -> new ValidateEmail(userRepository).validate(usuario(UserType.ROLE_GUEST))).doesNotThrowAnyException();
        verify(userRepository).existsByEmail(EMAIL);
    }

    @Test
    void deveLancarExcecaoQuandoCpfJaCadastrado() {
        when(userRepository.existsByCpf(CPF)).thenReturn(true);
        assertThatThrownBy(() -> new ValidateCpf(userRepository).validate(usuario(UserType.ROLE_GUEST)))
                .isInstanceOf(ValidateRegisterException.class)
                .hasMessage("CPF is already registered!");
    }

    @Test
    void naoDeveLancarExcecaoQuandoCpfLivre() {
        when(userRepository.existsByCpf(CPF)).thenReturn(false);
        assertThatCode(() -> new ValidateCpf(userRepository).validate(usuario(UserType.ROLE_GUEST))).doesNotThrowAnyException();
    }

    @Test
    void deveLancarExcecaoQuandoUsernameEmUso() {
        when(userRepository.existsByUserName(USERNAME)).thenReturn(true);
        assertThatThrownBy(() -> new ValidateUserName(userRepository).validate(usuario(UserType.ROLE_GUEST)))
                .isInstanceOf(ValidateRegisterException.class)
                .hasMessage("Username is already taken!");
    }

    @Test
    void naoDeveLancarExcecaoQuandoUsernameLivre() {
        when(userRepository.existsByUserName(USERNAME)).thenReturn(false);
        assertThatCode(() -> new ValidateUserName(userRepository).validate(usuario(UserType.ROLE_HOST))).doesNotThrowAnyException();
    }

    @Test
    void deveLancarExcecaoQuandoTipoForAdministrador() {
        assertThatThrownBy(() -> new ValidateRoleAdministrator().validate(usuario(UserType.ROLE_ADMINISTRATOR)))
                .isInstanceOf(ValidateRegisterException.class)
                .hasMessage("Não é permitido criar usuários com perfil ADMINISTRATOR.");
    }

    @Test
    void devePermitirTiposHospedeEAnfitriao() {
        assertThatCode(() -> new ValidateRoleAdministrator().validate(usuario(UserType.ROLE_GUEST))).doesNotThrowAnyException();
        assertThatCode(() -> new ValidateRoleAdministrator().validate(usuario(UserType.ROLE_HOST))).doesNotThrowAnyException();
    }

    private UserRequestDto usuario(UserType tipo) {
        return new UserRequestDto(EMAIL, "Cooper", USERNAME, CPF, "123456", "ROLE", tipo, "(11) 99999-9999", "Rua A");
    }
}
