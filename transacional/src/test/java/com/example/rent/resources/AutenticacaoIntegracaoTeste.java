package com.example.rent.resources;

import com.example.rent.entities.User;
import com.example.rent.enums.UserStats;
import com.example.rent.enums.UserType;
import com.example.rent.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@ActiveProfiles("local")
@AutoConfigureMockMvc
@SpringBootTest
class AutenticacaoIntegracaoTeste {

    private static final String ID_USUARIO = "usr-auth";
    private static final String EMAIL = "ana.auth@x.test";
    private static final String SENHA = "senha-123";
    private static final String ROTA_PROTEGIDA = "/invites/pending";
    private static final String CORPO_LOGIN = "{\"email\":\"%s\",\"password\":\"%s\"}";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${ead.auth.jwtSecret}")
    private String segredo;

    @BeforeEach
    void salvarUsuario() {
        userRepository.saveAndFlush(User.builder()
                .id(ID_USUARIO).email(EMAIL).userName("ana.auth").password(passwordEncoder.encode(SENHA))
                .userType(UserType.ROLE_GUEST).stats(UserStats.AVAILABLE).build());
    }

    @Test
    void loginRetorna200ComTokenEId() throws Exception {
        mockMvc.perform(login(EMAIL, SENHA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.userId").value(ID_USUARIO))
                .andExpect(jsonPath("$.type").value("Bearer"));
    }

    @Test
    void loginRetorna401ComCorpoVazioPorSenhaErrada() throws Exception {
        mockMvc.perform(login(EMAIL, "errada")).andExpect(status().isUnauthorized()).andExpect(content().string(""));
    }

    @Test
    void loginRetorna401ComCorpoVazioPorEmailInexistente() throws Exception {
        mockMvc.perform(login("nao.existe@x.test", SENHA)).andExpect(status().isUnauthorized()).andExpect(content().string(""));
    }

    @Test
    void deveAutenticarEndpointProtegidoComTokenEmitidoPeloProprioLogin() throws Exception {
        MvcResult resultado = mockMvc.perform(login(EMAIL, SENHA)).andReturn();
        String token = JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");
        mockMvc.perform(comToken(token)).andExpect(status().isOk());
    }

    @Test
    void tokenEmitidoPeloCadastralAutenticaEmEndpointProtegido() throws Exception {
        mockMvc.perform(comToken(tokenNoFormatoDoCadastral(segredo))).andExpect(status().isOk());
    }

    @Test
    void healthCheckEPublicoEAsDemaisMetricasExigemAutenticacao() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarEndpointProtegidoSemToken() throws Exception {
        mockMvc.perform(get(ROTA_PROTEGIDA)).andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarTokenComAssinaturaInvalida() throws Exception {
        mockMvc.perform(comToken(tokenNoFormatoDoCadastral("outro-segredo-qualquer-com-mais-de-32-caracteres-xyz"))).andExpect(status().isUnauthorized());
    }

    private MockHttpServletRequestBuilder login(String email, String senha) {
        return post("/auth").contentType(MediaType.APPLICATION_JSON).content(CORPO_LOGIN.formatted(email, senha));
    }

    private MockHttpServletRequestBuilder comToken(String token) {
        return get(ROTA_PROTEGIDA).header("Authorization", "Bearer " + token);
    }

    private String tokenNoFormatoDoCadastral(String chave) {
        return Jwts.builder()
                .setSubject(ID_USUARIO)
                .claim("roles", "ROLE_GUEST")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 14400000))
                .signWith(SignatureAlgorithm.HS512, chave)
                .compact();
    }
}
