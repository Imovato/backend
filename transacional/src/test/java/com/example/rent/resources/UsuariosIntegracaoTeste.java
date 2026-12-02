package com.example.rent.resources;

import com.example.rent.config.AdminSeedRunner;
import com.example.rent.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@ActiveProfiles("local")
@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "ADMIN1_USERNAME=root1", "ADMIN1_PASSWORD=segredo-admin", "ADMIN1_EMAIL=admin1@x.test"
})
class UsuariosIntegracaoTeste {

    private static final String SENHA = "senha-123";
    private static final String CADASTRO = """
            {"email":"%s","name":"Usuario","userName":"%s","cpf":"%s","password":"senha-123","role":"R","type":"%s","phone":"1","address":"x","campoExtra":"ignorado"}""";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminSeedRunner adminSeedRunner;

    @Test
    void cadastroRetorna201SemCorpoELoginFunciona() throws Exception {
        String sufixo = sufixo();
        mockMvc.perform(cadastro(sufixo, "ROLE_GUEST")).andExpect(status().isCreated()).andExpect(content().string(""));
        mockMvc.perform(login("g" + sufixo + "@x.test", SENHA)).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void cadastroDuplicadoRetorna400ComMensagem() throws Exception {
        String sufixo = sufixo();
        mockMvc.perform(cadastro(sufixo, "ROLE_GUEST")).andExpect(status().isCreated());
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(CADASTRO.formatted("g" + sufixo + "@x.test", "outro" + sufixo, "cpf-o" + sufixo, "ROLE_GUEST")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Email is already registered!")).andExpect(jsonPath("$.timestamp").exists());
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(CADASTRO.formatted("o" + sufixo + "@x.test", "g" + sufixo, "cpf-p" + sufixo, "ROLE_GUEST")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Username is already taken!"));
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(CADASTRO.formatted("p" + sufixo + "@x.test", "q" + sufixo, "cpf" + sufixo, "ROLE_GUEST")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("CPF is already registered!"));
    }

    @Test
    void cadastroDeAdministradorRetorna400() throws Exception {
        String sufixo = sufixo();
        mockMvc.perform(cadastro(sufixo, "ROLE_ADMINISTRATOR")).andExpect(status().isBadRequest());
    }

    @Test
    void permissoesDeUsuarioPorPerfil() throws Exception {
        String sufixoA = sufixo();
        String sufixoB = sufixo();
        mockMvc.perform(cadastro(sufixoA, "ROLE_GUEST")).andExpect(status().isCreated());
        mockMvc.perform(cadastro(sufixoB, "ROLE_HOST")).andExpect(status().isCreated());
        String tokenA = token("g" + sufixoA + "@x.test", SENHA);
        String tokenB = token("h" + sufixoB + "@x.test", SENHA);
        String tokenAdmin = token("admin1@x.test", "segredo-admin");
        String idA = userRepository.findUserByEmail("g" + sufixoA + "@x.test").orElseThrow().getId();
        mockMvc.perform(com(get("/users"), tokenA)).andExpect(status().isForbidden());
        mockMvc.perform(com(get("/users"), tokenAdmin)).andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray()).andExpect(jsonPath("$.size").value(3));
        mockMvc.perform(com(get("/users/" + idA), tokenA)).andExpect(status().isOk()).andExpect(jsonPath("$.type").value("ROLE_GUEST")).andExpect(jsonPath("$.password").isNotEmpty());
        mockMvc.perform(com(get("/users/" + idA), tokenB)).andExpect(status().isForbidden());
        mockMvc.perform(com(get("/users/" + idA), tokenAdmin)).andExpect(status().isOk());
        mockMvc.perform(com(get("/users/inexistente"), tokenAdmin)).andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("Usuário não encontrado."));
        mockMvc.perform(com(get("/users/email/g" + sufixoA + "@x.test"), tokenA)).andExpect(status().isOk());
        mockMvc.perform(com(get("/users/email/nao@x.test"), tokenA)).andExpect(status().isNotFound()).andExpect(content().string("Usuário não encontrado para esse email!"));
    }

    @Test
    void atualizacaoRespeitaTipoEPosseECriptografaSenha() throws Exception {
        String sufixo = sufixo();
        mockMvc.perform(cadastro(sufixo, "ROLE_GUEST")).andExpect(status().isCreated());
        String email = "g" + sufixo + "@x.test";
        String token = token(email, SENHA);
        String id = userRepository.findUserByEmail(email).orElseThrow().getId();
        String corpoNovaSenha = CADASTRO.formatted(email, "g" + sufixo, "cpf" + sufixo, "ROLE_GUEST").replace(SENHA, "nova-senha");
        mockMvc.perform(com(put("/users/" + id), token).contentType(MediaType.APPLICATION_JSON).content(corpoNovaSenha.replace("\"Usuario\"", "\"Renomeado\"")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Renomeado"));
        mockMvc.perform(login(email, "nova-senha")).andExpect(status().isOk());
        mockMvc.perform(com(put("/users/" + id), token).contentType(MediaType.APPLICATION_JSON).content(corpoNovaSenha.replace("ROLE_GUEST\"", "ROLE_HOST\"")))
                .andExpect(status().isForbidden()).andExpect(content().string("Você não pode executar essa ação"));
    }

    @Test
    void exclusaoDesativaOUsuarioSemApagarORegistro() throws Exception {
        String sufixo = sufixo();
        mockMvc.perform(cadastro(sufixo, "ROLE_GUEST")).andExpect(status().isCreated());
        String email = "g" + sufixo + "@x.test";
        String id = userRepository.findUserByEmail(email).orElseThrow().getId();
        mockMvc.perform(com(delete("/users/" + id), token(email, SENHA))).andExpect(status().isOk()).andExpect(content().string("Usuário deletado!"));
        assertThat(userRepository.findById(id).orElseThrow().getStats().name()).isEqualTo("UNAVAILABLE");
    }

    @Test
    void seedCriaAdministradorENaoDuplicaNaSegundaExecucao() {
        long antes = userRepository.count();
        adminSeedRunner.run(null);
        assertThat(userRepository.count()).isEqualTo(antes);
        assertThat(userRepository.findById("admin-1").orElseThrow().getEmail()).isEqualTo("admin1@x.test");
    }

    private String sufixo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private MockHttpServletRequestBuilder cadastro(String sufixo, String tipo) {
        String prefixo = "ROLE_HOST".equals(tipo) ? "h" : "g";
        return post("/users").contentType(MediaType.APPLICATION_JSON)
                .content(CADASTRO.formatted(prefixo + sufixo + "@x.test", prefixo + sufixo, "cpf" + sufixo, tipo));
    }

    private MockHttpServletRequestBuilder login(String email, String senha) {
        return post("/auth").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, senha));
    }

    private MockHttpServletRequestBuilder com(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token);
    }

    private String token(String email, String senha) throws Exception {
        ResultActions resposta = mockMvc.perform(login(email, senha)).andExpect(status().isOk());
        return JsonPath.read(resposta.andReturn().getResponse().getContentAsString(), "$.token");
    }
}
