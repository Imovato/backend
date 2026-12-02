package com.example.rent.resources;

import com.example.rent.service.ImageService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@ActiveProfiles("local")
@AutoConfigureMockMvc
@SpringBootTest
class AcomodacoesIntegracaoTeste {

    private static final String SENHA = "senha-123";
    private static final String USUARIO = "{\"email\":\"%s\",\"name\":\"N\",\"userName\":\"%s\",\"cpf\":\"%s\",\"password\":\"senha-123\",\"type\":\"%s\"}";
    private static final String DADOS = "{\"title\":\"%s\",\"neighborhood\":\"Centro\",\"codAddress\":\"%s\",\"city\":\"Porto Alegre\","
            + "\"description\":\"Descricao\",\"address\":\"Rua A\",\"state\":\"RS\",\"price\":2500.00,\"streetNumber\":%d,"
            + "\"imageQuantity\":3,\"accommodationType\":\"%s\",\"maxOccupancy\":4,\"roomCount\":2,\"bathroomCount\":1,"
            + "\"allowsPets\":true,\"isSharedHosting\":false}";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ImageService imageService;

    @BeforeEach
    void simularCloudinary() {
        when(imageService.uploadImages(any())).thenReturn(List.of("https://img/1.jpg", "https://img/2.jpg", "https://img/3.jpg"));
    }

    @Test
    void criarAcomodacaoRetorna201ComLocationECorpoSemHostIdENemStatus() throws Exception {
        String token = token("ROLE_HOST");
        mockMvc.perform(envio(HttpMethod.POST, "/accommodations", dados("Casa A", cep(), 1, "house"), 3, token))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/accommodations/")))
                .andExpect(jsonPath("$.accommodationType").value("HOUSE"))
                .andExpect(jsonPath("$.imageQuantity").value(3))
                .andExpect(jsonPath("$.imagesUrls.length()").value(3))
                .andExpect(jsonPath("$.hostId").doesNotExist())
                .andExpect(jsonPath("$.stats").doesNotExist());
    }

    @Test
    void hospedeNaoPodeCriarAcomodacao() throws Exception {
        mockMvc.perform(envio(HttpMethod.POST, "/accommodations", dados("X", cep(), 1, "house"), 3, token("ROLE_GUEST")))
                .andExpect(status().isForbidden());
    }

    @Test
    void casaDuplicadaRetorna400ComMensagemMasApartamentoNoMesmoEnderecoEPermitido() throws Exception {
        String token = token("ROLE_HOST");
        String cep = cep();
        mockMvc.perform(envio(HttpMethod.POST, "/accommodations", dados("Casa", cep, 7, "HOUSE"), 3, token)).andExpect(status().isCreated());
        mockMvc.perform(envio(HttpMethod.POST, "/accommodations", dados("Outra casa", cep, 7, "HOUSE"), 3, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("HOUSE is already registered!"))
                .andExpect(jsonPath("$.timestamp").exists());
        mockMvc.perform(envio(HttpMethod.POST, "/accommodations", dados("Apto", cep, 7, "APARTMENT"), 3, token)).andExpect(status().isCreated());
    }

    @Test
    void editarCasaSemMudarEnderecoMantemImagensQuandoNaoHaArquivos() throws Exception {
        String token = token("ROLE_HOST");
        String id = criar(token, dados("Casa", cep(), 9, "HOUSE"));
        String dadosEditados = dados("Casa editada", cepDe(id), 9, "HOUSE");
        mockMvc.perform(envio(HttpMethod.PUT, "/accommodations/" + id, dadosEditados, 0, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Casa editada"))
                .andExpect(jsonPath("$.imagesUrls.length()").value(3));
    }

    @Test
    void editarCasaNaoEBloqueadoPorApartamentoQueJaDividiaOEndereco() throws Exception {
        String token = token("ROLE_HOST");
        String cep = cep();
        String id = criar(token, dados("Casa", cep, 5, "HOUSE"));
        criar(token, dados("Apto", cep, 5, "APARTMENT"));
        mockMvc.perform(envio(HttpMethod.PUT, "/accommodations/" + id, dados("Casa editada", cep, 5, "HOUSE"), 0, token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Casa editada"));
    }

    @Test
    void mudarEnderecoDaCasaParaOEnderecoDeOutraRetorna400() throws Exception {
        String token = token("ROLE_HOST");
        String cepOcupado = cep();
        criar(token, dados("Casa 1", cepOcupado, 8, "HOUSE"));
        String id = criar(token, dados("Casa 2", cep(), 8, "HOUSE"));
        mockMvc.perform(envio(HttpMethod.PUT, "/accommodations/" + id, dados("Casa 2", cepOcupado, 8, "HOUSE"), 0, token))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("HOUSE is already registered!"));
    }

    @Test
    void edicaoEExclusaoRespeitamDono() throws Exception {
        String dono = token("ROLE_HOST");
        String outro = token("ROLE_HOST");
        String id = criar(dono, dados("Casa", cep(), 3, "HOUSE"));
        mockMvc.perform(envio(HttpMethod.PUT, "/accommodations/" + id, dados("X", cep(), 3, "APARTMENT"), 0, outro))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.message").value("Você não tem permissão para esta ação."));
        mockMvc.perform(com(delete("/accommodations/" + id), outro)).andExpect(status().isForbidden());
        mockMvc.perform(com(delete("/accommodations/" + id), dono)).andExpect(status().isNoContent());
        mockMvc.perform(get("/accommodations/" + id)).andExpect(status().isOk());
    }

    @Test
    void consultasPublicasRetornam404ComMensagemQuandoNaoExiste() throws Exception {
        mockMvc.perform(get("/accommodations/inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Acomodação não encontrada para o ID fornecido."))
                .andExpect(jsonPath("$.timestamp").exists());
        mockMvc.perform(get("/accommodations")).andExpect(status().isOk());
    }

    @Test
    void atualizarEExcluirInexistentesRetornam404ComMensagensProprias() throws Exception {
        String token = token("ROLE_HOST");
        mockMvc.perform(envio(HttpMethod.PUT, "/accommodations/nao-existe", dados("X", cep(), 1, "APARTMENT"), 0, token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Acomodação não encontrada para o ID fornecido. Atualização não realizada."));
        mockMvc.perform(com(delete("/accommodations/nao-existe"), token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Acomodação não encontrada para o ID fornecido. Exclusão não realizada."));
    }

    @Test
    void uploadDeImagensExigeAutenticacaoEDevolveUmaUrlPorArquivo() throws Exception {
        MockMultipartFile arquivo = new MockMultipartFile("files", "a.jpg", "image/jpeg", new byte[]{1});
        when(imageService.uploadImages(any())).thenReturn(List.of("https://img/x.jpg"));
        mockMvc.perform(multipart("/images").file(arquivo)).andExpect(status().isUnauthorized());
        mockMvc.perform(com(multipart("/images").file(arquivo), token("ROLE_GUEST")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0]").value("https://img/x.jpg"));
    }

    private String criar(String token, String dados) throws Exception {
        String corpo = mockMvc.perform(envio(HttpMethod.POST, "/accommodations", dados, 3, token))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.id");
    }

    private String cepDe(String id) throws Exception {
        String corpo = mockMvc.perform(get("/accommodations/" + id)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.codAddress");
    }

    private MockHttpServletRequestBuilder envio(HttpMethod metodo, String caminho, String dados, int imagens, String token) {
        MockMultipartHttpServletRequestBuilder requisicao = multipart(metodo, caminho)
                .file(new MockMultipartFile("dados", "", MediaType.APPLICATION_JSON_VALUE, dados.getBytes()));
        for (int i = 0; i < imagens; i++) {
            requisicao.file(new MockMultipartFile("images", "i" + i + ".jpg", "image/jpeg", new byte[]{1}));
        }
        return com(requisicao, token);
    }

    private String dados(String titulo, String cep, int numero, String tipo) {
        return DADOS.formatted(titulo, cep, numero, tipo);
    }

    private String cep() {
        return "CEP-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private MockHttpServletRequestBuilder com(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token);
    }

    private String token(String tipo) throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String email = sufixo + "@x.test";
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(USUARIO.formatted(email, sufixo, sufixo, tipo)))
                .andExpect(status().isCreated());
        String corpo = mockMvc.perform(post("/auth").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, SENHA)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.token");
    }
}
