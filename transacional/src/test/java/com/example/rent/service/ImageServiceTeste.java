package com.example.rent.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.when;

class ImageServiceTeste {

    private Uploader uploader;
    private ImageService servico;

    @BeforeEach
    void prepararServico() {
        Cloudinary cloudinary = Mockito.mock(Cloudinary.class);
        uploader = Mockito.mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        servico = new ImageService(cloudinary);
    }

    @Test
    void deveDevolverUmaUrlPorArquivoNaOrdemDeEnvio() throws IOException {
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of("secure_url", "https://img/1.jpg"), Map.of("secure_url", "https://img/2.jpg"));
        List<String> urls = servico.uploadImages(List.of(arquivo("a"), arquivo("b")));
        assertThat(urls).containsExactly("https://img/1.jpg", "https://img/2.jpg");
    }

    @Test
    void deveLancarExcecaoQuandoListaForVazia() {
        assertThatThrownBy(() -> servico.uploadImages(List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Envie ao menos uma imagem.");
    }

    @Test
    void deveLancarExcecaoQuandoListaForNula() {
        assertThatThrownBy(() -> servico.uploadImages(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveEncapsularFalhaDoCloudinaryEmRuntimeException() throws IOException {
        when(uploader.upload(any(), anyMap())).thenThrow(new IOException("fora do ar"));
        assertThatThrownBy(() -> servico.uploadImages(List.of(arquivo("a"))))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Erro ao fazer upload para Cloudinary");
    }

    private MultipartFile arquivo(String nome) {
        return new MockMultipartFile("files", nome + ".jpg", "image/jpeg", new byte[]{1, 2});
    }
}
