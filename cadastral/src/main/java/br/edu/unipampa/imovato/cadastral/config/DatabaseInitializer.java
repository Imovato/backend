package br.edu.unipampa.imovato.cadastral.config;

import br.edu.unipampa.imovato.cadastral.entities.Role;
import br.edu.unipampa.imovato.cadastral.entities.User;
import br.edu.unipampa.imovato.cadastral.enums.UserType;
import br.edu.unipampa.imovato.cadastral.enums.UserStats;
import br.edu.unipampa.imovato.cadastral.repository.RoleRepository;
import br.edu.unipampa.imovato.cadastral.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.UUID;

@Configuration
@Slf4j
public class DatabaseInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_BOOTSTRAP_ENABLED:false}")
    private boolean adminBootstrapEnabled;

    @Value("${ADMIN_BOOTSTRAP_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_BOOTSTRAP_USERNAME:}")
    private String adminUsername;

    @Value("${ADMIN_BOOTSTRAP_NAME:}")
    private String adminName;

    @Value("${ADMIN_BOOTSTRAP_CPF:}")
    private String adminCpf;

    @Value("${ADMIN_BOOTSTRAP_PASSWORD:}")
    private String adminPassword;

    public DatabaseInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        for (UserType type : UserType.values()) {
            roleRepository.findByRoleName(type)
                    .orElseGet(() -> roleRepository.save(new Role(UUID.randomUUID().toString(), type)));
        }

        if (adminBootstrapEnabled) {
            bootstrapAdministrator();
        }
    }

    private void bootstrapAdministrator() {
        requireValue("ADMIN_BOOTSTRAP_EMAIL", adminEmail);
        requireValue("ADMIN_BOOTSTRAP_USERNAME", adminUsername);
        requireValue("ADMIN_BOOTSTRAP_NAME", adminName);
        requireValue("ADMIN_BOOTSTRAP_CPF", adminCpf);
        requireValue("ADMIN_BOOTSTRAP_PASSWORD", adminPassword);

        Role administratorRole = roleRepository.findByRoleName(UserType.ROLE_ADMINISTRATOR)
                .orElseThrow(() -> new IllegalStateException("ROLE_ADMINISTRATOR was not initialized"));

        User user = userRepository.findUserByEmail(adminEmail).orElseGet(() -> {
            User newUser = new User();
            newUser.setId(UUID.randomUUID().toString());
            newUser.setEmail(adminEmail);
            newUser.setUserName(adminUsername);
            newUser.setName(adminName);
            newUser.setCpf(adminCpf);
            newUser.setPassword(passwordEncoder.encode(adminPassword));
            newUser.setCreationDate(LocalDateTime.now());
            return newUser;
        });

        user.setType(UserType.ROLE_ADMINISTRATOR);
        user.setStats(UserStats.AVAILABLE);
        user.setLastUpdateDate(LocalDateTime.now());
        user.getRoles().add(administratorRole);
        userRepository.save(user);

		log.info("Administrator bootstrap completed");
    }

    private void requireValue(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be set when ADMIN_BOOTSTRAP_ENABLED=true");
        }
    }
}
