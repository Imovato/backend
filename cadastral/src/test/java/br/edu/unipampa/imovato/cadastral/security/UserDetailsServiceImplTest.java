package br.edu.unipampa.imovato.cadastral.security;

import br.edu.unipampa.imovato.cadastral.config.security.UserDetailsImpl;
import br.edu.unipampa.imovato.cadastral.config.security.UserDetailsServiceImpl;
import br.edu.unipampa.imovato.cadastral.entities.User;
import br.edu.unipampa.imovato.cadastral.enums.UserStats;
import br.edu.unipampa.imovato.cadastral.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.DisabledException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Test
    void activeUserIsEnabled() {
        User user = User.builder()
                .id("user-1")
                .email("user@example.com")
                .stats(UserStats.AVAILABLE)
                .build();
        when(userRepository.findUserByEmail(user.getEmail())).thenReturn(Optional.of(user));

        UserDetailsImpl details = (UserDetailsImpl) new UserDetailsServiceImpl(userRepository)
                .loadUserByUsername(user.getEmail());

        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void unavailableUserCannotAuthenticate() {
        User user = User.builder()
                .id("user-1")
                .email("user@example.com")
                .stats(UserStats.UNAVAILABLE)
                .build();
        when(userRepository.findUserByEmail(user.getEmail())).thenReturn(Optional.of(user));

        assertThrows(DisabledException.class, () -> new UserDetailsServiceImpl(userRepository)
                .loadUserByUsername(user.getEmail()));
    }
}
