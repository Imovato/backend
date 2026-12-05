package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.client.AccommodationClient;
import br.edu.unipampa.imovato.transacional.config.security.SecurityUtil;
import br.edu.unipampa.imovato.transacional.dto.BookingDto;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import br.edu.unipampa.imovato.transacional.entities.User;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import br.edu.unipampa.imovato.transacional.enums.UserStats;
import br.edu.unipampa.imovato.transacional.exceptions.BookingConflictException;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingInviteRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.repository.GuestBookingRepository;
import br.edu.unipampa.imovato.transacional.repository.UserRepository;
import br.edu.unipampa.imovato.transacional.sender.AccommodationStatusSender;
import br.edu.unipampa.imovato.transacional.service.UserService;
import br.edu.unipampa.imovato.transacional.service.payment.PaymentGateway;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingServiceImplBusinessRulesTest {

    @Test
    void createBookingRejectsDuplicateParticipantsBeforeReadingAccommodation() {
        BookingServiceImpl service = service(mock(AccommodationRepository.class), mock(UserRepository.class),
                mock(BookingRepository.class), mock(AccommodationStatusSender.class), mock(PaymentGateway.class));

        assertThatThrownBy(() -> service.createBooking(
                new BookingDto("acc-1", List.of("guest-1", "guest-1"), 1), "guest-1"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Os participantes da reserva devem ser válidos e únicos");
    }

    @Test
    void createBookingAddsOwnerAndMarksAccommodationAsBooking() {
        AccommodationRepository accommodationRepository = mock(AccommodationRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        BookingRepository bookingRepository = mock(BookingRepository.class);
        AccommodationStatusSender statusSender = mock(AccommodationStatusSender.class);
        Accommodation accommodation = accommodation("acc-1", StatusAccommodation.AVAILABLE, 2, 1000.0);
        User guest = user("guest-1", UserStats.AVAILABLE);
        User owner = user("owner-1", UserStats.AVAILABLE);

        when(accommodationRepository.findByIdForUpdate("acc-1")).thenReturn(Optional.of(accommodation));
        when(userRepository.findById("guest-1")).thenReturn(Optional.of(guest));
        when(userRepository.findById("owner-1")).thenReturn(Optional.of(owner));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingServiceImpl service = service(accommodationRepository, userRepository, bookingRepository,
                statusSender, mock(PaymentGateway.class));

        Booking saved = service.createBooking(new BookingDto("acc-1", List.of("guest-1"), 1), "owner-1");

        assertThat(saved.getOwnerId()).isEqualTo("owner-1");
        assertThat(saved.getStatusReservation()).isEqualTo(StatusReservation.WAITING_PAYMENT);
        assertThat(saved.getGuests()).extracting(guestBooking -> guestBooking.getGuest().getId())
                .containsExactly("guest-1", "owner-1");
        assertThat(accommodation.getStatus()).isEqualTo(StatusAccommodation.BOOKING);
        verify(statusSender).sendStatusUpdate("acc-1", StatusAccommodation.UNAVAILABLE);
    }

    @Test
    void payBookingRejectsExpiredBookingWithoutChargingGateway() throws Exception {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        PaymentGateway paymentGateway = mock(PaymentGateway.class);
        UserService userService = mock(UserService.class);
        Booking booking = payableBooking();
        booking.setExpiresDate(LocalDateTime.now().minusMinutes(1));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));

        BookingServiceImpl service = service(null, null, bookingRepository, null, paymentGateway, userService);

        assertThatThrownBy(() -> {
            try (var security = mockStaticUser("guest-1")) {
                service.payBooking(10L, "guest-1");
            }
        }).isInstanceOf(BookingConflictException.class)
                .hasMessage("O prazo de pagamento da reserva expirou");

        verify(paymentGateway, never()).charge(any());
    }

    @Test
    void payBookingKeepsParticipantUnpaidWhenGatewayDeclines() throws Exception {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        PaymentGateway paymentGateway = mock(PaymentGateway.class);
        UserService userService = mock(UserService.class);
        Booking booking = payableBooking();
        User guest = booking.getGuests().getFirst().getGuest();
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        when(userService.findById("guest-1")).thenReturn(Optional.of(guest));
        when(paymentGateway.charge(any())).thenReturn(
                new PaymentGateway.PaymentResult("txn-declined", "mock", PaymentGateway.PaymentStatus.DECLINED));

        BookingServiceImpl service = service(null, null, bookingRepository, null, paymentGateway, userService);

        assertThatThrownBy(() -> {
            try (var security = mockStaticUser("guest-1")) {
                service.payBooking(10L, "guest-1");
            }
        }).isInstanceOf(Exception.class)
                .hasMessage("Pagamento recusado pelo provedor.");

        assertThat(booking.getGuests().getFirst().isPaid()).isFalse();
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    private static BookingServiceImpl service(AccommodationRepository accommodationRepository,
                                               UserRepository userRepository,
                                               BookingRepository bookingRepository,
                                               AccommodationStatusSender statusSender,
                                               PaymentGateway paymentGateway) {
        return service(accommodationRepository, userRepository, bookingRepository, statusSender,
                paymentGateway, mock(UserService.class));
    }

    private static BookingServiceImpl service(AccommodationRepository accommodationRepository,
                                               UserRepository userRepository,
                                               BookingRepository bookingRepository,
                                               AccommodationStatusSender statusSender,
                                               PaymentGateway paymentGateway,
                                               UserService userService) {
        return new BookingServiceImpl(accommodationRepository, userRepository, bookingRepository, userService,
                mock(AccommodationClient.class), statusSender, mock(BookingInviteRepository.class),
                mock(GuestBookingRepository.class), paymentGateway, mock(RefundService.class));
    }

    private static Booking payableBooking() {
        Accommodation accommodation = accommodation("acc-1", StatusAccommodation.BOOKING, 1, 1000.0);
        User guest = user("guest-1", UserStats.AVAILABLE);
        GuestBooking participant = new GuestBooking();
        participant.setGuest(guest);
        participant.setPaid(false);
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setOwnerId("guest-1");
        booking.setAccommodation(accommodation);
        booking.setGuests(List.of(participant));
        booking.setStatusReservation(StatusReservation.WAITING_PAYMENT);
        booking.setInitialDate(LocalDate.now().plusDays(1));
        booking.setEndDate(LocalDate.now().plusMonths(1));
        booking.setExpiresDate(LocalDateTime.now().plusDays(1));
        participant.setReservation(booking);
        return booking;
    }

    private static Accommodation accommodation(String id, StatusAccommodation status, int capacity, double price) {
        Accommodation accommodation = new Accommodation();
        accommodation.setId(id);
        accommodation.setStatus(status);
        accommodation.setGuestCapacity(capacity);
        accommodation.setPrice(price);
        return accommodation;
    }

    private static User user(String id, UserStats stats) {
        User user = new User();
        user.setId(id);
        user.setStats(stats);
        return user;
    }

    private static org.mockito.MockedStatic<SecurityUtil> mockStaticUser(String userId) {
        org.mockito.MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class);
        security.when(SecurityUtil::getAuthenticatedUserId).thenReturn(userId);
        security.when(SecurityUtil::isAuthenticatedAdmin).thenReturn(false);
        return security;
    }
}
