package com.example.rent.service.impl;

import com.example.rent.config.security.UserDatailsImpl;
import com.example.rent.dto.BookingDto;
import com.example.rent.dto.BookingInviteRequestDto;
import com.example.rent.dto.ReservedPropertyDto;
import com.example.rent.entities.Accommodation;
import com.example.rent.entities.Booking;
import com.example.rent.entities.GuestBooking;
import com.example.rent.entities.User;
import com.example.rent.enums.StatusAccommodation;
import com.example.rent.enums.StatusReservation;
import com.example.rent.enums.UserType;
import com.example.rent.exceptions.AccommodationUnavailableException;
import com.example.rent.exceptions.BusinessException;
import com.example.rent.exceptions.InviteBadRequestException;
import com.example.rent.exceptions.ResourceNotFoundException;
import com.example.rent.mapper.AccommodationMapper;
import com.example.rent.repository.AccommodationRepository;
import com.example.rent.repository.BookingRepository;
import com.example.rent.repository.UserRepository;
import com.example.rent.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingServiceImplReservaTeste {

    private static final String ID_ACOMODACAO = "acc-1";
    private static final String ID_HOSPEDE = "guest-1";

    private AccommodationRepository accommodationRepository;
    private BookingRepository bookingRepository;
    private UserRepository userRepository;
    private UserService userService;
    private BookingServiceImpl servico;

    @BeforeEach
    void prepararServico() {
        accommodationRepository = Mockito.mock(AccommodationRepository.class);
        bookingRepository = Mockito.mock(BookingRepository.class);
        userRepository = Mockito.mock(UserRepository.class);
        userService = Mockito.mock(UserService.class);
        servico = new BookingServiceImpl(userService);
        servico.accommodationRepository = accommodationRepository;
        servico.bookingRepository = bookingRepository;
        servico.userRepository = userRepository;
        servico.accommodationMapper = new AccommodationMapper();
        when(bookingRepository.save(any(Booking.class))).thenAnswer(chamada -> chamada.getArgument(0));
        when(userRepository.findById(ID_HOSPEDE)).thenReturn(Optional.of(usuario(ID_HOSPEDE)));
    }

    @AfterEach
    void limparContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveMarcarReservaComoBookingNaMesmaTransacaoUsandoLockPessimista() throws Exception {
        Accommodation acomodacao = acomodacao(StatusAccommodation.AVAILABLE);
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.of(acomodacao));
        Booking reserva = servico.createBooking(new BookingDto(ID_ACOMODACAO, List.of(ID_HOSPEDE), 3));
        assertThat(reserva.getStatusReservation()).isEqualTo(StatusReservation.WAITING_PAYMENT);
        assertThat(acomodacao.getStatus()).isEqualTo(StatusAccommodation.BOOKING);
        verify(accommodationRepository, never()).findById(any());
        assertThat(BookingServiceImpl.class.getMethod("createBooking", BookingDto.class).isAnnotationPresent(Transactional.class)).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = StatusAccommodation.class, names = {"BOOKING", "RENTED", "UNAVAILABLE"})
    void deveRecusarReservaQuandoAcomodacaoNaoEstaDisponivel(StatusAccommodation status) {
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.of(acomodacao(status)));
        assertThatThrownBy(() -> servico.createBooking(new BookingDto(ID_ACOMODACAO, List.of(ID_HOSPEDE), 3)))
                .isInstanceOf(AccommodationUnavailableException.class)
                .hasMessage("O imóvel não está disponível para reserva.");
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void deveRecusarReservaQuandoAcomodacaoNaoTemStatus() {
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.of(acomodacao(null)));
        assertThatThrownBy(() -> servico.createBooking(new BookingDto(ID_ACOMODACAO, List.of(ID_HOSPEDE), 3)))
                .isInstanceOf(AccommodationUnavailableException.class);
    }

    @Test
    void deveLancarNaoEncontradoQuandoAcomodacaoDaReservaNaoExistir() {
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servico.createBooking(new BookingDto(ID_ACOMODACAO, List.of(ID_HOSPEDE), 3)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Imóvel não encontrado");
    }

    @Test
    void deveLancarNaoEncontradoQuandoHospedeDaReservaNaoExistir() {
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.of(acomodacao(StatusAccommodation.AVAILABLE)));
        when(userRepository.findById("fantasma")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servico.createBooking(new BookingDto(ID_ACOMODACAO, List.of("fantasma"), 3)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Usuário não encontrado");
    }

    @Test
    void deveRecusarPeriodoDeLocacaoInvalidoEQuantidadeDeHospedesAcimaDaCapacidade() {
        assertThatThrownBy(() -> servico.createBooking(new BookingDto(ID_ACOMODACAO, List.of(ID_HOSPEDE), 13)))
                .isInstanceOf(BusinessException.class);
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.of(acomodacao(StatusAccommodation.AVAILABLE)));
        BookingDto excedeCapacidade = new BookingDto(ID_ACOMODACAO, List.of("a", "b", "c", "d", "e"), 3);
        assertThatThrownBy(() -> servico.createBooking(excedeCapacidade)).isInstanceOf(RuntimeException.class);
    }

    @ParameterizedTest
    @EnumSource(value = StatusAccommodation.class, names = {"BOOKING", "RENTED"})
    void deveLiberarAcomodacaoAoCancelarReserva(StatusAccommodation statusAtual) throws Exception {
        Accommodation acomodacao = acomodacao(statusAtual);
        Booking reserva = reserva(StatusReservation.WAITING_PAYMENT, acomodacao);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(reserva));
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.of(acomodacao));
        Booking cancelada = servico.cancelBooking(10L);
        assertThat(cancelada.getStatusReservation()).isEqualTo(StatusReservation.CANCELED);
        assertThat(acomodacao.getStatus()).isEqualTo(StatusAccommodation.AVAILABLE);
        verify(accommodationRepository).save(acomodacao);
    }

    @Test
    void naoDeveReativarAcomodacaoDesativadaPeloAnfitriaoAoCancelarReserva() throws Exception {
        Accommodation acomodacao = acomodacao(StatusAccommodation.UNAVAILABLE);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(reserva(StatusReservation.WAITING_PAYMENT, acomodacao)));
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.of(acomodacao));
        servico.cancelBooking(10L);
        assertThat(acomodacao.getStatus()).isEqualTo(StatusAccommodation.UNAVAILABLE);
        verify(accommodationRepository, never()).save(any());
    }

    @Test
    void naoDeveLiberarAcomodacaoQuandoReservaJaEstavaCancelada() throws Exception {
        Accommodation acomodacao = acomodacao(StatusAccommodation.BOOKING);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(reserva(StatusReservation.CANCELED, acomodacao)));
        servico.cancelBooking(10L);
        verify(accommodationRepository, never()).findByIdForUpdate(any());
        verify(bookingRepository, never()).save(any());
        assertThat(acomodacao.getStatus()).isEqualTo(StatusAccommodation.BOOKING);
    }

    @Test
    void deveLiberarAcomodacaoEmReservasExpiradasNoAgendador() {
        Accommodation primeira = acomodacao(StatusAccommodation.BOOKING);
        Accommodation segunda = acomodacao(StatusAccommodation.BOOKING);
        segunda.setId("acc-2");
        when(bookingRepository.findByStatusReservationAndExpiresDateBefore(any(), any(LocalDateTime.class)))
                .thenReturn(List.of(reserva(StatusReservation.WAITING_PAYMENT, primeira), reservaComAcomodacao(11L, segunda)));
        when(accommodationRepository.findByIdForUpdate(ID_ACOMODACAO)).thenReturn(Optional.of(primeira));
        when(accommodationRepository.findByIdForUpdate("acc-2")).thenReturn(Optional.of(segunda));
        assertThat(servico.cancelExpiredBookings()).isEqualTo(2);
        assertThat(primeira.getStatus()).isEqualTo(StatusAccommodation.AVAILABLE);
        assertThat(segunda.getStatus()).isEqualTo(StatusAccommodation.AVAILABLE);
        verify(bookingRepository, times(2)).save(any(Booking.class));
    }

    @Test
    void deveBuscarSomenteReservasAguardandoPagamentoNoAgendador() {
        when(bookingRepository.findByStatusReservationAndExpiresDateBefore(any(), any(LocalDateTime.class))).thenReturn(List.of());
        assertThat(servico.cancelExpiredBookings()).isZero();
        ArgumentCaptor<StatusReservation> status = ArgumentCaptor.forClass(StatusReservation.class);
        verify(bookingRepository).findByStatusReservationAndExpiresDateBefore(status.capture(), any(LocalDateTime.class));
        assertThat(status.getValue()).isEqualTo(StatusReservation.WAITING_PAYMENT);
        verify(accommodationRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void deveRetornarDetalhesDaAcomodacaoLidosDaPropriaEntidadeNasReservasDoUsuario() throws Exception {
        autenticarComo(ID_HOSPEDE);
        Accommodation acomodacao = acomodacao(StatusAccommodation.BOOKING);
        acomodacao.setTitle("Casa da praia");
        when(userService.findById(ID_HOSPEDE)).thenReturn(Optional.of(usuario(ID_HOSPEDE)));
        when(bookingRepository.findDistinctByGuests_Guest_IdAndStatusReservationNot(ID_HOSPEDE, StatusReservation.CANCELED))
                .thenReturn(List.of(reserva(StatusReservation.WAITING_PAYMENT, acomodacao)));
        List<ReservedPropertyDto> reservadas = servico.getReservedPropertiesByUser(ID_HOSPEDE);
        assertThat(reservadas).hasSize(1);
        assertThat(reservadas.get(0).accommodationDetails().title()).isEqualTo("Casa da praia");
        assertThat(reservadas.get(0).accommodationDetails().id()).isEqualTo(ID_ACOMODACAO);
    }

    @Test
    void deveRecusarConviteQuandoAcomodacaoNaoForCompartilhada() {
        Accommodation acomodacao = acomodacao(StatusAccommodation.BOOKING);
        acomodacao.setSharedHosting(false);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(reserva(StatusReservation.WAITING_PAYMENT, acomodacao)));
        assertThatThrownBy(() -> servico.createBookingInvite(10L, new BookingInviteRequestDto(ID_HOSPEDE)))
                .isInstanceOf(InviteBadRequestException.class)
                .hasMessageContaining("coliving");
    }

    private void autenticarComo(String id) {
        UserDatailsImpl detalhes = UserDatailsImpl.build(User.builder().id(id).userType(UserType.ROLE_GUEST).build());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(detalhes, null, detalhes.getAuthorities()));
    }

    private Accommodation acomodacao(StatusAccommodation status) {
        return Accommodation.builder().id(ID_ACOMODACAO).title("Imovel").price(new BigDecimal("1000.00"))
                .guestCapacity(4).sharedHosting(true).status(status).build();
    }

    private Booking reserva(StatusReservation status, Accommodation acomodacao) {
        Booking reserva = new Booking();
        reserva.setId(10L);
        reserva.setAccommodation(acomodacao);
        reserva.setStatusReservation(status);
        reserva.setGuests(new ArrayList<>(List.of(hospede())));
        return reserva;
    }

    private Booking reservaComAcomodacao(Long id, Accommodation acomodacao) {
        Booking reserva = reserva(StatusReservation.WAITING_PAYMENT, acomodacao);
        reserva.setId(id);
        return reserva;
    }

    private GuestBooking hospede() {
        GuestBooking hospede = new GuestBooking();
        hospede.setGuest(usuario(ID_HOSPEDE));
        return hospede;
    }

    private User usuario(String id) {
        return User.builder().id(id).name("Hospede").userType(UserType.ROLE_GUEST).build();
    }
}
