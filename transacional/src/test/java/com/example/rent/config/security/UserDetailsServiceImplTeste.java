package com.example.rent.config.security;

import com.example.rent.entities.User;
import com.example.rent.enums.UserType;
import com.example.rent.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class UserDetailsServiceImplTeste {

    private static final String EMAIL = "ana@x.test";

    private UserRepository userRepository;
    private UserDetailsServiceImpl servico;

    @BeforeEach
    void prepararServico() {
        userRepository = Mockito.mock(UserRepository.class);
        servico = new UserDetailsServiceImpl(userRepository);
    }

    @Test
    void deveCarregarUsuarioComSenhaIdEAutoridadeDoTipo() {
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(usuario(UserType.ROLE_HOST)));
        UserDetails detalhes = servico.loadUserByUsername(EMAIL);
        assertThat(detalhes.getPassword()).isEqualTo("hash-bcrypt");
        assertThat(detalhes.getUsername()).isEqualTo("ana");
        assertThat(((UserDatailsImpl) detalhes).getUserId()).isEqualTo("usr-1");
        assertThat(detalhes.getAuthorities()).extracting("authority").containsExactly("ROLE_HOST");
    }

    @Test
    void deveLancarExcecaoQuandoEmailNaoExiste() {
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servico.loadUserByUsername(EMAIL)).isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void deveManterUsuarioDesativadoHabilitadoComoNoCadastral() {
        when(userRepository.findUserByEmail(EMAIL)).thenReturn(Optional.of(usuario(UserType.ROLE_GUEST)));
        assertThat(servico.loadUserByUsername(EMAIL).isEnabled()).isTrue();
    }

    private User usuario(UserType tipo) {
        return User.builder().id("usr-1").email(EMAIL).userName("ana").password("hash-bcrypt").userType(tipo).build();
    }
}
