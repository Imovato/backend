package br.edu.unipampa.imovato.cadastral.repository;

import br.edu.unipampa.imovato.cadastral.entities.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import br.edu.unipampa.imovato.cadastral.enums.UserType;

import java.util.Optional;


public interface RoleRepository extends JpaRepository<Role, String> {

    Optional<Role> findByRoleName(UserType roleName);

}
