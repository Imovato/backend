package com.example.rent.config;

import com.example.rent.entities.User;
import com.example.rent.enums.UserStats;
import com.example.rent.enums.UserType;
import com.example.rent.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminSeedRunnerTeste {

    private MockEnvironment ambiente;
    private UserRepository userRepository;
    private AdminSeedRunner runner;

    @BeforeEach
    void prepararRunner() {
        ambiente = new MockEnvironment();
        userRepository = Mockito.mock(UserRepository.class);
        PasswordEncoder codificador = Mockito.mock(PasswordEncoder.class);
        when(codificador.encode("segredo")).thenReturn("hash");
        runner = new AdminSeedRunner(ambiente, userRepository, codificador);
    }

    @Test
    void deveCriarAdministradoresQuandoNaoExistirem() {
        configurar(1);
        configurar(2);
        runner.run(null);
        ArgumentCaptor<User> capturado = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(2)).save(capturado.capture());
        User primeiro = capturado.getAllValues().get(0);
        assertThat(primeiro.getId()).isEqualTo("admin-1");
        assertThat(primeiro.getUserType()).isEqualTo(UserType.ROLE_ADMINISTRATOR);
        assertThat(primeiro.getStats()).isEqualTo(UserStats.AVAILABLE);
        assertThat(primeiro.getPassword()).isEqualTo("hash");
    }

    @Test
    void naoDeveDuplicarQuandoAdministradorJaExistePorId() {
        configurar(1);
        when(userRepository.existsById("admin-1")).thenReturn(true);
        runner.run(null);
        verify(userRepository, never()).save(any());
    }

    @Test
    void naoDeveDuplicarQuandoEmailJaExiste() {
        configurar(1);
        when(userRepository.existsByEmail("admin1@x.test")).thenReturn(true);
        runner.run(null);
        verify(userRepository, never()).save(any());
    }

    @Test
    void deveFalharComNomesDasVariaveisAusentes() {
        ambiente.setProperty("ADMIN3_USERNAME", "root3");
        assertThatThrownBy(() -> runner.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN3_PASSWORD")
                .hasMessageContaining("ADMIN3_EMAIL");
    }

    @Test
    void naoDeveCriarNadaQuandoNenhumaVariavelEstiverConfigurada() {
        runner.run(null);
        verify(userRepository, never()).save(any());
    }

    private void configurar(int posicao) {
        ambiente.setProperty("ADMIN" + posicao + "_USERNAME", "root" + posicao);
        ambiente.setProperty("ADMIN" + posicao + "_PASSWORD", "segredo");
        ambiente.setProperty("ADMIN" + posicao + "_EMAIL", "admin" + posicao + "@x.test");
    }
}
