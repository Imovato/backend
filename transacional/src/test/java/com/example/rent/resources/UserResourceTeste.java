package com.example.rent.resources;

import com.example.rent.dto.UserRequestDto;
import com.example.rent.dto.UserResponseDto;
import com.example.rent.entities.User;
import com.example.rent.enums.UserType;
import com.example.rent.mapper.UserMapper;
import com.example.rent.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserResourceTeste {

    private static final String EMAIL = "ana@x.test";

    private UserService userService;
    private UserResource resource;

    @BeforeEach
    void prepararResource() {
        userService = Mockito.mock(UserService.class);
        resource = new UserResource(userService, new UserMapper());
    }

    @Test
    void deveRetornar201SemCorpoAoSalvarUsuario() {
        UserRequestDto dto = dto(UserType.ROLE_GUEST);
        when(userService.register(dto)).thenReturn(usuario());
        ResponseEntity<Void> resposta = resource.saveUser(dto);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resposta.getBody()).isNull();
    }

    @Test
    void deveNegarAtualizacaoQuandoTipoForAlterado() {
        when(userService.findByIdOrThrow("u1")).thenReturn(usuario());
        ResponseEntity<Object> resposta = resource.updateUser(dto(UserType.ROLE_HOST), "u1");
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(resposta.getBody()).isEqualTo("Você não pode executar essa ação");
        verify(userService, never()).update(any(), any());
    }

    @Test
    void deveAtualizarQuandoTipoForIgualEUsuarioForDono() {
        User usuario = usuario();
        when(userService.findByIdOrThrow("u1")).thenReturn(usuario);
        when(userService.update(usuario, dto(UserType.ROLE_GUEST))).thenReturn(usuario);
        ResponseEntity<Object> resposta = resource.updateUser(dto(UserType.ROLE_GUEST), "u1");
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((UserResponseDto) resposta.getBody()).email()).isEqualTo(EMAIL);
    }

    @Test
    void deveRetornar404ComTextoQuandoEmailNaoExiste() {
        when(userService.findByEmail(EMAIL)).thenReturn(Optional.empty());
        ResponseEntity<Object> resposta = resource.getUserByEmail(EMAIL);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resposta.getBody()).isEqualTo("Usuário não encontrado para esse email!");
    }

    @Test
    void deveRetornarUsuarioPorEmail() {
        when(userService.findByEmail(EMAIL)).thenReturn(Optional.of(usuario()));
        ResponseEntity<Object> resposta = resource.getUserByEmail(EMAIL);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((UserResponseDto) resposta.getBody()).id()).isEqualTo("u1");
    }

    @Test
    void deveVerificarPosseAoBuscarPorId() {
        User usuario = usuario();
        when(userService.findByIdOrThrow("u1")).thenReturn(usuario);
        assertThat(resource.getUserById("u1").getBody().id()).isEqualTo("u1");
        verify(userService).isOwnerOrAdmin(usuario);
    }

    @Test
    void deveListarUsuariosPaginadosComoDto() {
        Pageable paginacao = PageRequest.of(0, 3);
        when(userService.findAll(paginacao)).thenReturn(new PageImpl<>(List.of(usuario()), paginacao, 1));
        Page<UserResponseDto> pagina = resource.getAllUsers(paginacao).getBody();
        assertThat(pagina.getContent()).extracting(UserResponseDto::email).containsExactly(EMAIL);
    }

    @Test
    void deveDesativarUsuarioERetornarMensagem() {
        User usuario = usuario();
        when(userService.findByIdOrThrow("u1")).thenReturn(usuario);
        ResponseEntity<Object> resposta = resource.deleteUser("u1");
        assertThat(resposta.getBody()).isEqualTo("Usuário deletado!");
        verify(userService).softDelete(usuario);
    }

    private UserRequestDto dto(UserType tipo) {
        return new UserRequestDto(EMAIL, "Ana", "ana", "111", "123456", "ROLE", tipo, null, null);
    }

    private User usuario() {
        return User.builder().id("u1").email(EMAIL).userType(UserType.ROLE_GUEST).build();
    }
}
