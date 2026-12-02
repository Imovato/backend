package com.example.rent.config;

import com.example.rent.entities.User;
import com.example.rent.enums.UserStats;
import com.example.rent.enums.UserType;
import com.example.rent.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Log4j2
@Component
@RequiredArgsConstructor
public class AdminSeedRunner implements ApplicationRunner {

    private static final int TOTAL_ADMINISTRADORES = 4;
    private static final String PREFIXO_ID = "admin-";
    private static final String MODELO_VARIAVEL = "ADMIN%d_%s";
    private static final List<String> CAMPOS = List.of("USERNAME", "PASSWORD", "EMAIL");
    private static final ZoneId UTC = ZoneId.of("UTC");

    private final Environment environment;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        for (int posicao = 1; posicao <= TOTAL_ADMINISTRADORES; posicao++) {
            semear(posicao);
        }
    }

    private void semear(int posicao) {
        List<String> ausentes = CAMPOS.stream().filter(campo -> valor(posicao, campo) == null).toList();
        if (ausentes.size() == CAMPOS.size()) {
            log.warn("Administrador {} não configurado, nada será criado", posicao);
            return;
        }
        if (!ausentes.isEmpty()) {
            throw new IllegalStateException("Configuração incompleta do administrador %d, variáveis ausentes: %s"
                    .formatted(posicao, ausentes.stream().map(campo -> MODELO_VARIAVEL.formatted(posicao, campo)).toList()));
        }
        criarSeAusente(posicao);
    }

    private void criarSeAusente(int posicao) {
        String id = PREFIXO_ID + posicao;
        String email = valor(posicao, "EMAIL");
        if (userRepository.existsById(id) || userRepository.existsByEmail(email)) {
            log.info("Administrador {} já existe, nada a fazer", posicao);
            return;
        }
        LocalDateTime agora = LocalDateTime.now(UTC);
        userRepository.save(User.builder()
                .id(id).email(email).userName(valor(posicao, "USERNAME"))
                .password(passwordEncoder.encode(valor(posicao, "PASSWORD")))
                .userType(UserType.ROLE_ADMINISTRATOR).stats(UserStats.AVAILABLE)
                .creationDate(agora).lastUpdateDate(agora).build());
        log.info("Administrador {} criado", posicao);
    }

    private String valor(int posicao, String campo) {
        String conteudo = environment.getProperty(MODELO_VARIAVEL.formatted(posicao, campo));
        return conteudo == null || conteudo.isBlank() ? null : conteudo;
    }
}
