package com.example.rent.service.impl;

import com.example.rent.config.security.UserDatailsImpl;
import com.example.rent.dto.AccommodationFilterDto;
import com.example.rent.dto.AccommodationRequestDto;
import com.example.rent.entities.Accommodation;
import com.example.rent.entities.User;
import com.example.rent.enums.AccommodationType;
import com.example.rent.enums.StatusAccommodation;
import com.example.rent.enums.UserType;
import com.example.rent.exceptions.ResourceNotFoundException;
import com.example.rent.exceptions.ValidateRegisterException;
import com.example.rent.mapper.AccommodationMapper;
import com.example.rent.repository.AccommodationRepository;
import com.example.rent.service.ImageService;
import com.example.rent.validations.accommodation.ValidationsRegisterAccommodation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccommodationServiceImplTeste {

    private static final String ID = "acc-1";
    private static final String DONO = "host-1";
    private static final List<MultipartFile> ARQUIVOS = List.of(new MockMultipartFile("images", "a.jpg", "image/jpeg", new byte[]{1}));

    private AccommodationRepository repositorio;
    private ImageService imageService;
    private ValidationsRegisterAccommodation validacao;
    private AccommodationServiceImpl servico;

    @BeforeEach
    void prepararServico() {
        repositorio = Mockito.mock(AccommodationRepository.class);
        imageService = Mockito.mock(ImageService.class);
        validacao = Mockito.mock(ValidationsRegisterAccommodation.class);
        servico = new AccommodationServiceImpl(repositorio, new AccommodationMapper(), imageService, List.of(validacao));
        when(repositorio.save(any(Accommodation.class))).thenAnswer(chamada -> chamada.getArgument(0));
        when(repositorio.saveAndFlush(any(Accommodation.class))).thenAnswer(chamada -> chamada.getArgument(0));
        when(imageService.uploadImages(any())).thenReturn(List.of("https://img/1.jpg"));
        autenticarComo(DONO, UserType.ROLE_HOST);
    }

    @AfterEach
    void limparContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveCriarAcomodacaoDisponivelComAnfitriaoLogadoEImagens() {
        Accommodation criada = servico.create(requisicao("Casa"), ARQUIVOS);
        assertThat(criada.getId()).isNotBlank();
        assertThat(criada.getHostId()).isEqualTo(DONO);
        assertThat(criada.getStatus()).isEqualTo(StatusAccommodation.AVAILABLE);
        assertThat(criada.getImagesUrls()).containsExactly("https://img/1.jpg");
        assertThat(criada.getImageCount()).isEqualTo(1);
        verify(validacao).validate(any(), anyString());
    }

    @Test
    void deveCriarAcomodacaoSemImagensQuandoNenhumArquivoForEnviado() {
        Accommodation criada = servico.create(requisicao("Casa"), List.of());
        assertThat(criada.getImagesUrls()).isEmpty();
        verify(imageService, never()).uploadImages(any());
    }

    @Test
    void naoDeveSalvarQuandoUmaValidacaoFalhar() {
        doThrow(new ValidateRegisterException("HOUSE is already registered!")).when(validacao).validate(any(), anyString());
        assertThatThrownBy(() -> servico.create(requisicao("Casa"), ARQUIVOS)).isInstanceOf(ValidateRegisterException.class);
        verify(repositorio, never()).save(any());
    }

    @Test
    void devePermitirAtualizacaoPeloDono() {
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        assertThat(servico.update(ID, requisicao("Novo titulo"), List.of()).getTitle()).isEqualTo("Novo titulo");
    }

    @Test
    void deveNegarEdicaoDeAcomodacaoDeOutroAnfitriao() {
        autenticarComo("outro", UserType.ROLE_HOST);
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        assertThatThrownBy(() -> servico.update(ID, requisicao("X"), List.of())).isInstanceOf(SecurityException.class);
        verify(repositorio, never()).saveAndFlush(any());
    }

    @Test
    void devePermitirEdicaoPorAdministradorEmAcomodacaoDeOutro() {
        autenticarComo("admin-1", UserType.ROLE_ADMINISTRATOR);
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        assertThatCode(() -> servico.update(ID, requisicao("Admin"), List.of())).doesNotThrowAnyException();
    }

    @Test
    void deveManterImagensQuandoAtualizacaoNaoEnviarArquivos() {
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        Accommodation atualizada = servico.update(ID, requisicao("Novo"), null);
        assertThat(atualizada.getImagesUrls()).containsExactly("antiga-1.jpg", "antiga-2.jpg");
        verify(imageService, never()).uploadImages(any());
    }

    @Test
    void deveSubstituirImagensQuandoAtualizacaoEnviarArquivos() {
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        Accommodation atualizada = servico.update(ID, requisicao("Novo"), ARQUIVOS);
        assertThat(atualizada.getImagesUrls()).containsExactly("https://img/1.jpg");
    }

    @Test
    void deveRetornarErroGenericoQuandoUploadFalharNaAtualizacao() {
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        when(imageService.uploadImages(any())).thenThrow(new RuntimeException("cloudinary fora do ar"));
        assertThatThrownBy(() -> servico.update(ID, requisicao("Novo"), ARQUIVOS))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Erro ao atualizar a acomodação. Verifique os dados fornecidos.");
    }

    @Test
    void deveLancarNaoEncontradoNaAtualizacaoComMensagemPropria() {
        when(repositorio.findById(ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servico.update(ID, requisicao("X"), List.of()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Acomodação não encontrada para o ID fornecido. Atualização não realizada.");
    }

    @Test
    void deveDesativarSemApagarNaExclusaoPeloDono() {
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        servico.delete(ID);
        ArgumentCaptor<Accommodation> capturada = ArgumentCaptor.forClass(Accommodation.class);
        verify(repositorio).save(capturada.capture());
        assertThat(capturada.getValue().getStatus()).isEqualTo(StatusAccommodation.UNAVAILABLE);
        verify(repositorio, never()).delete(any(Accommodation.class));
    }

    @Test
    void deveNegarExclusaoDeAcomodacaoDeOutroAnfitriao() {
        autenticarComo("outro", UserType.ROLE_HOST);
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        assertThatThrownBy(() -> servico.delete(ID)).isInstanceOf(SecurityException.class);
    }

    @Test
    void deveLancarNaoEncontradoNaExclusaoComMensagemPropria() {
        when(repositorio.findById(ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servico.delete(ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Acomodação não encontrada para o ID fornecido. Exclusão não realizada.");
    }

    @Test
    void deveBuscarPorIdOuLancarNaoEncontrado() {
        when(repositorio.findById(ID)).thenReturn(Optional.of(existente()));
        when(repositorio.findById("x")).thenReturn(Optional.empty());
        assertThat(servico.findByIdOrThrow(ID).getId()).isEqualTo(ID);
        assertThatThrownBy(() -> servico.findByIdOrThrow("x"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Acomodação não encontrada para o ID fornecido.");
    }

    @Test
    void deveConsultarRepositorioOrdenandoPorIdAoBuscarPorFiltros() {
        when(repositorio.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(existente()));
        AccommodationFilterDto filtro = new AccommodationFilterDto(null, null, null, null, null, null, null, null, null, null);
        assertThat(servico.findByFilters(filtro)).hasSize(1);
        ArgumentCaptor<Sort> ordenacao = ArgumentCaptor.forClass(Sort.class);
        verify(repositorio).findAll(any(Specification.class), ordenacao.capture());
        assertThat(ordenacao.getValue()).isEqualTo(Sort.by("id"));
    }

    private void autenticarComo(String id, UserType tipo) {
        UserDatailsImpl detalhes = UserDatailsImpl.build(User.builder().id(id).userType(tipo).build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(detalhes, null, detalhes.getAuthorities()));
    }

    private Accommodation existente() {
        return Accommodation.builder().id(ID).hostId(DONO).title("Antigo").status(StatusAccommodation.AVAILABLE)
                .type(AccommodationType.APARTMENT).imagesUrls(new ArrayList<>(List.of("antiga-1.jpg", "antiga-2.jpg"))).build();
    }

    private AccommodationRequestDto requisicao(String titulo) {
        return new AccommodationRequestDto(titulo, null, "90010-000", "Porto Alegre", "Descricao", null, "RS",
                BigDecimal.TEN, 12, null, AccommodationType.APARTMENT, 4, 1, 1, true, false, null);
    }
}
