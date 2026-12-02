package com.example.rent.config.security;

import com.example.rent.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final String USUARIO_NAO_ENCONTRADO = "Usuário não encontrado para o email: ";

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findUserByEmail(email)
                .map(UserDatailsImpl::build)
                .orElseThrow(() -> new UsernameNotFoundException(USUARIO_NAO_ENCONTRADO + email));
    }
}
