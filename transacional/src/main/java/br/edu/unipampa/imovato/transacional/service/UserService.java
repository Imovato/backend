package br.edu.unipampa.imovato.transacional.service;

import br.edu.unipampa.imovato.transacional.entities.User;

import java.util.Optional;
import java.util.UUID;

public interface UserService {

    Optional<User> findById(String id);

}
