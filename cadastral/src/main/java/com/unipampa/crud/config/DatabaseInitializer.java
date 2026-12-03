package com.unipampa.crud.config;

import com.unipampa.crud.entities.Role;
import com.unipampa.crud.enums.UserType;
import com.unipampa.crud.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.UUID;

@Configuration
public class DatabaseInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;

    public DatabaseInitializer(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public void run(String... args) {
        if (roleRepository.count() == 0) {
            roleRepository.saveAll(Arrays.stream(UserType.values())
                    .map(type -> new Role(UUID.randomUUID().toString(), type))
                    .toList());
        }
    }
}
