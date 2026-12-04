package br.edu.unipampa.imovato.transacional.repository;

import br.edu.unipampa.imovato.transacional.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

}
