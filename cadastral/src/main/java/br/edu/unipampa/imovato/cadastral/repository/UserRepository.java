package br.edu.unipampa.imovato.cadastral.repository;

import br.edu.unipampa.imovato.cadastral.entities.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {

    @EntityGraph(attributePaths = {"roles"}, type = EntityGraph.EntityGraphType.FETCH)
    Optional<User> findUserByEmail(String email);

    boolean existsByUserName(String username);

    boolean existsByEmail(String email);

    boolean existsByCpf(String cpf);

    @EntityGraph(attributePaths = {"roles"}, type = EntityGraph.EntityGraphType.FETCH)
    Optional<User> findByUserName(String username);

}
