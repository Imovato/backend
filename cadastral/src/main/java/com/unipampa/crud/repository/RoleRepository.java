package com.unipampa.crud.repository;

import com.unipampa.crud.entities.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import com.unipampa.crud.enums.UserType;

import java.util.Optional;


public interface RoleRepository extends JpaRepository<Role, String> {

    Optional<Role> findByRoleName(UserType roleName);

}
