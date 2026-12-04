package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.entities.User;
import br.edu.unipampa.imovato.transacional.repository.UserRepository;
import br.edu.unipampa.imovato.transacional.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;


@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public Optional<User> findById(String id) {
      return userRepository.findById(id);
    }

}
