package br.edu.unipampa.imovato.cadastral.config.security;

import br.edu.unipampa.imovato.cadastral.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    public static final String USER_NOT_FOUND = "Usuário não encontrado para o id de usuário: ";

    private final UserRepository userRepository;

    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        try {
            // O parâmetro 'username' agora contém o email
            var user = userRepository.findUserByEmail(username);
            var opt = user.orElseThrow(() -> new UsernameNotFoundException(USER_NOT_FOUND + username));
			ensureActive(opt);
			return UserDetailsImpl.build(opt);
        } catch (UsernameNotFoundException | DisabledException e) {
            throw e;
        } catch (Exception e) {
            throw new UsernameNotFoundException("Erro de conectividade ou ao carregar os dados do usuário: " + username, e);
        }
    }

    public UserDetails loadUserByUserId(String userId) throws AuthenticationCredentialsNotFoundException {
            var user = userRepository.findById(userId);
            var userModel = user.orElseThrow(() -> new AuthenticationCredentialsNotFoundException(USER_NOT_FOUND + userId));
			ensureActive(userModel);
			return UserDetailsImpl.build(userModel);

    }

    private void ensureActive(br.edu.unipampa.imovato.cadastral.entities.User user) {
        if (user.getStats() == br.edu.unipampa.imovato.cadastral.enums.UserStats.UNAVAILABLE) {
            throw new DisabledException("Usuário desativado");
        }
    }
}
