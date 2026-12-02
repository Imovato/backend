package com.example.rent.service.impl;

import com.example.rent.config.security.UserDatailsImpl;
import com.example.rent.dto.UserRequestDto;
import com.example.rent.entities.User;
import com.example.rent.enums.UserStats;
import com.example.rent.enums.UserType;
import com.example.rent.exceptions.ResourceNotFoundException;
import com.example.rent.exceptions.ValidateRegisterException;
import com.example.rent.mapper.UserMapper;
import com.example.rent.repository.UserRepository;
import com.example.rent.validations.signup.ValidationsSignup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplTeste {

    private static final String SENHA = "123456";
    private static final String HASH = "hash-bcrypt";

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private ValidationsSignup validacao;
    private UserServiceImpl servico;

    @BeforeEach
    void prepararServico() {
        userRepository = Mockito.mock(UserRepository.class);
        passwordEncoder = Mockito.mock(PasswordEncoder.class);
        validacao = Mockito.mock(ValidationsSignup.class);
        servico = new UserServiceImpl(userRepository, passwordEncoder, new UserMapper(), List.of(validacao));
        when(passwordEncoder.encode(SENHA)).thenReturn(HASH);
        when(userRepository.save(any(User.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @AfterEach
    void limparContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveSalvarUsuarioComSenhaCriptografadaEStatusDisponivel() {
        User salvo = servico.register(dto(UserType.ROLE_GUEST, SENHA));
        assertThat(salvo.getPassword()).isEqualTo(HASH);
        assertThat(salvo.getStats()).isEqualTo(UserStats.AVAILABLE);
        assertThat(salvo.getUserType()).isEqualTo(UserType.ROLE_GUEST);
        assertThat(salvo.getId()).isNotBlank();
        assertThat(salvo.getCreationDate()).isNotNull().isEqualTo(salvo.getLastUpdateDate());
    }

    @Test
    void naoDeveSalvarQuandoUmaValidacaoFalhar() {
        doThrow(new ValidateRegisterException("Email is already registered!")).when(validacao).validate(any());
        assertThatThrownBy(() -> servico.register(dto(UserType.ROLE_GUEST, SENHA))).isInstanceOf(ValidateRegisterException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoUsuarioNaoExiste() {
        when(userRepository.findById("x")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servico.findByIdOrThrow("x")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deveRetornarUsuarioExistente() {
        when(userRepository.findById("u1")).thenReturn(Optional.of(usuario("u1")));
        assertThat(servico.findByIdOrThrow("u1").getId()).isEqualTo("u1");
    }

    @Test
    void deveDesativarUsuarioSemRemoverRegistro() {
        User usuario = usuario("u1");
        servico.softDelete(usuario);
        ArgumentCaptor<User> capturado = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(capturado.capture());
        assertThat(capturado.getValue().getStats()).isEqualTo(UserStats.UNAVAILABLE);
        verify(userRepository, never()).delete(any());
        verify(userRepository, never()).deleteById(any());
    }

    @Test
    void deveAtualizarSomenteCamposInformadosECriptografarNovaSenha() {
        User usuario = usuario("u1");
        UserRequestDto dto = new UserRequestDto(null, "Novo Nome", null, null, SENHA, null, UserType.ROLE_GUEST, null, null);
        User atualizado = servico.update(usuario, dto);
        assertThat(atualizado.getName()).isEqualTo("Novo Nome");
        assertThat(atualizado.getEmail()).isEqualTo("ana@x.test");
        assertThat(atualizado.getPassword()).isEqualTo(HASH);
        assertThat(atualizado.getLastUpdateDate()).isNotNull();
    }

    @Test
    void deveManterSenhaAtualQuandoAtualizacaoNaoTrouxerSenha() {
        User usuario = usuario("u1");
        UserRequestDto dto = new UserRequestDto(null, "Outro", null, null, " ", null, UserType.ROLE_GUEST, null, null);
        assertThat(servico.update(usuario, dto).getPassword()).isEqualTo("hash-antigo");
    }

    @Test
    void devePermitirAcessoAoProprioUsuario() {
        autenticarComo("u1", UserType.ROLE_GUEST);
        assertThatCode(() -> servico.isOwnerOrAdmin(usuario("u1"))).doesNotThrowAnyException();
    }

    @Test
    void devePermitirAcessoAAdministrador() {
        autenticarComo("admin-1", UserType.ROLE_ADMINISTRATOR);
        assertThatCode(() -> servico.isOwnerOrAdmin(usuario("u1"))).doesNotThrowAnyException();
    }

    @Test
    void deveNegarAcessoAOutroUsuarioNaoAdministrador() {
        autenticarComo("u2", UserType.ROLE_HOST);
        assertThatThrownBy(() -> servico.isOwnerOrAdmin(usuario("u1"))).isInstanceOf(AccessDeniedException.class);
    }

    private void autenticarComo(String id, UserType tipo) {
        User autenticado = User.builder().id(id).userType(tipo).build();
        UserDatailsImpl detalhes = UserDatailsImpl.build(autenticado);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(detalhes, null, detalhes.getAuthorities()));
    }

    private UserRequestDto dto(UserType tipo, String senha) {
        return new UserRequestDto("ana@x.test", "Ana", "ana", "111", senha, "ROLE", tipo, null, null);
    }

    private User usuario(String id) {
        return User.builder().id(id).email("ana@x.test").name("Ana").password("hash-antigo")
                .userType(UserType.ROLE_GUEST).stats(UserStats.AVAILABLE).build();
    }
}
