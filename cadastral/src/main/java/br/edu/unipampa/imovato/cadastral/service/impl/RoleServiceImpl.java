package br.edu.unipampa.imovato.cadastral.service.impl;

import br.edu.unipampa.imovato.cadastral.entities.Role;
import br.edu.unipampa.imovato.cadastral.repository.RoleRepository;
import br.edu.unipampa.imovato.cadastral.enums.UserType;
import br.edu.unipampa.imovato.cadastral.service.RoleService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class RoleServiceImpl implements RoleService {

    private RoleRepository roleRepository;

    public RoleServiceImpl(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public Optional<Role> findByName(String name) {
        return roleRepository.findByRoleName(UserType.valueOf(name));
    }
}
