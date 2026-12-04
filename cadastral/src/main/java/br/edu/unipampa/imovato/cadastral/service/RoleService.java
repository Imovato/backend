package br.edu.unipampa.imovato.cadastral.service;

import br.edu.unipampa.imovato.cadastral.entities.Role;

import java.util.Optional;

public interface RoleService {

    Optional<Role> findByName(String name);


}
