package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.client.AccommodationClient;
import br.edu.unipampa.imovato.transacional.dto.AccommodationDetailsDto;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteRequestDto;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteResponseDto;
import br.edu.unipampa.imovato.transacional.dto.InviteRespondRequestDto;
import br.edu.unipampa.imovato.transacional.dto.InviteRespondResponseDto;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.entities.BookingInvite;
import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import br.edu.unipampa.imovato.transacional.entities.User;
import br.edu.unipampa.imovato.transacional.enums.InviteStatus;
import br.edu.unipampa.imovato.transacional.exceptions.InviteConflictException;
import br.edu.unipampa.imovato.transacional.repository.BookingInviteRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.repository.UserRepository;
import br.edu.unipampa.imovato.transacional.service.UserService;
import br.edu.unipampa.imovato.transacional.service.payment.PaymentGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplInviteTest {

    @Test
    void createBookingInviteReturnsExpectedResponse() throws Exception {
        UserService userService = Mockito.mock(UserService.class);
        BookingRepository bookingRepository = Mockito.mock(BookingRepository.class);
        UserRepository userRepository = Mockito.mock(UserRepository.class);
        BookingInviteRepository bookingInviteRepository = Mockito.mock(BookingInviteRepository.class);
        AccommodationClient accommodationClient = Mockito.mock(AccommodationClient.class);

        BookingServiceImpl service = new BookingServiceImpl(
                null, userRepository, bookingRepository, userService,
                accommodationClient, null, bookingInviteRepository, null);

        Accommodation accommodation = new Accommodation();
        accommodation.setId("acc-1");
        accommodation.setPrice(1000.0);
        accommodation.setGuestCapacity(3);

        Booking booking = new Booking();
        booking.setId(10L);
        booking.setAccommodation(accommodation);
        booking.setGuests(List.of(new GuestBooking()));

        User guest = new User();
        guest.setId("guest-1");
        guest.setName("Ana Souza");
        guest.setEmail("ana@example.com");
        GuestBooking existingGuest = new GuestBooking();
        existingGuest.setGuest(guest);
        existingGuest.setReservation(booking);
        booking.setGuests(List.of(existingGuest));

        AccommodationDetailsDto details = new AccommodationDetailsDto(
                "acc-1",
                "title",
                "neighborhood",
                "cod",
                "city",
                "description",
                "address",
                "state",
                BigDecimal.valueOf(1000.0),
                12,
                1,
                "COLIVING",
                3,
                1,
                1,
                true,
                true,
                List.of()
        );

        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking));
        when(userRepository.findById("guest-1")).thenReturn(Optional.of(guest));
        when(accommodationClient.getAccommodationById("acc-1")).thenReturn(details);

        BookingInvite savedInvite = new BookingInvite();
        savedInvite.setId(50L);
        savedInvite.setBooking(booking);
        savedInvite.setGuest(guest);
        savedInvite.setStatus(InviteStatus.PENDING);
        savedInvite.setShareAmount(BigDecimal.valueOf(500.00));
        savedInvite.setDeadline(LocalDateTime.now().plusDays(3));

        when(bookingInviteRepository.save(any(BookingInvite.class))).thenReturn(savedInvite);

        BookingInviteResponseDto response = service.createBookingInvite(10L, new BookingInviteRequestDto("guest-1"));

        assertThat(response.inviteId()).isEqualTo("50");
        assertThat(response.bookingId()).isEqualTo("10");
        assertThat(response.guestId()).isEqualTo("guest-1");
        assertThat(response.status()).isEqualTo(InviteStatus.PENDING);
    }

    @Test
    void respondToInviteAcceptsPendingInvite() {
        BookingInviteRepository bookingInviteRepository = Mockito.mock(BookingInviteRepository.class);
        InviteServiceImpl inviteService = new InviteServiceImpl(
                bookingInviteRepository,
                Mockito.mock(AccommodationClient.class));

        BookingInvite invite = new BookingInvite();
        invite.setId(99L);
        invite.setStatus(InviteStatus.PENDING);

        when(bookingInviteRepository.findById(99L)).thenReturn(Optional.of(invite));
        when(bookingInviteRepository.save(any(BookingInvite.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InviteRespondResponseDto response = inviteService.respondToInvite(99L, new InviteRespondRequestDto(InviteStatus.ACCEPTED));

        assertThat(response.inviteId()).isEqualTo("99");
        assertThat(response.status()).isEqualTo(InviteStatus.ACCEPTED);
    }

    @Test
    void respondToInviteRejectsAlreadyAnsweredInvite() {
        BookingInviteRepository bookingInviteRepository = Mockito.mock(BookingInviteRepository.class);
        InviteServiceImpl inviteService = new InviteServiceImpl(
                bookingInviteRepository,
                Mockito.mock(AccommodationClient.class));

        BookingInvite invite = new BookingInvite();
        invite.setId(100L);
        invite.setStatus(InviteStatus.DECLINED);

        when(bookingInviteRepository.findById(100L)).thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> inviteService.respondToInvite(100L, new InviteRespondRequestDto(InviteStatus.ACCEPTED)))
                .isInstanceOf(InviteConflictException.class)
                .hasMessage("Este convite já foi respondido");
    }

    @Test
    void getBookingInvitesReturnsInviteResponses() throws Exception {
        BookingRepository bookingRepository = Mockito.mock(BookingRepository.class);
        BookingInviteRepository bookingInviteRepository = Mockito.mock(BookingInviteRepository.class);
        BookingServiceImpl service = new BookingServiceImpl(
                null, null, bookingRepository, null,
                null, null, bookingInviteRepository, null);

        User guest = new User();
        guest.setId("guest-1");
        guest.setName("Ana Souza");
        guest.setEmail("ana@example.com");
        Accommodation accommodation = new Accommodation();
        accommodation.setPrice(1000.0);
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setAccommodation(accommodation);
        GuestBooking guestBooking = new GuestBooking();
        guestBooking.setGuest(guest);
        guestBooking.setReservation(booking);
        booking.setGuests(List.of(guestBooking));
        BookingInvite invite = new BookingInvite();
        invite.setId(50L);
        invite.setGuest(guest);
        invite.setStatus(InviteStatus.PENDING);
        invite.setShareAmount(BigDecimal.valueOf(500.00));
        invite.setDeadline(LocalDateTime.now().plusDays(3));
        invite.setCreatedAt(LocalDateTime.now());

        BookingInvite duplicateInvite = new BookingInvite();
        duplicateInvite.setId(51L);
        duplicateInvite.setGuest(guest);
        duplicateInvite.setStatus(InviteStatus.ACCEPTED);
        duplicateInvite.setShareAmount(BigDecimal.valueOf(500.00));
        duplicateInvite.setDeadline(LocalDateTime.now().plusDays(3));
        duplicateInvite.setCreatedAt(LocalDateTime.now().plusSeconds(1));

        when(bookingRepository.existsById(10L)).thenReturn(true);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking));
        when(bookingInviteRepository.findByBooking_Id(10L)).thenReturn(List.of(invite, duplicateInvite));

        List<BookingInviteResponseDto> responses = service.getBookingInvites(10L);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().inviteId()).isEqualTo("51");
        assertThat(responses.getFirst().bookingId()).isEqualTo("10");
        assertThat(responses.getFirst().guestId()).isEqualTo("guest-1");
        assertThat(responses.getFirst().guestName()).isEqualTo("Ana Souza");
        assertThat(responses.getFirst().guestEmail()).isEqualTo("ana@example.com");
        assertThat(responses.getFirst().status()).isEqualTo(InviteStatus.ACCEPTED);
        assertThat(responses.getFirst().paid()).isFalse();
        assertThat(responses.getFirst().owner()).isTrue();
    }

    @Test
    void payBookingMarksOnlyThePayingParticipant() throws Exception {
        BookingRepository bookingRepository = Mockito.mock(BookingRepository.class);
        UserService userService = Mockito.mock(UserService.class);
        PaymentGateway paymentGateway = Mockito.mock(PaymentGateway.class);
        BookingServiceImpl service = new BookingServiceImpl(
                null, null, bookingRepository, userService,
                null, null, null, null, paymentGateway);

        Accommodation accommodation = new Accommodation();
        accommodation.setId("acc-1");
        accommodation.setPrice(1000.0);
        User owner = new User();
        owner.setId("owner-1");
        User guest = new User();
        guest.setId("guest-1");
        GuestBooking ownerBooking = new GuestBooking();
        ownerBooking.setGuest(owner);
        GuestBooking guestBooking = new GuestBooking();
        guestBooking.setGuest(guest);
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setAccommodation(accommodation);
        booking.setGuests(List.of(ownerBooking, guestBooking));
        booking.setStatusReservation(br.edu.unipampa.imovato.transacional.enums.StatusReservation.WAITING_PAYMENT);
        booking.setInitialDate(LocalDate.of(2026, 1, 1));
        booking.setEndDate(LocalDate.of(2026, 2, 1));

        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking));
        when(userService.findById("guest-1")).thenReturn(Optional.of(guest));
        when(paymentGateway.charge(any())).thenReturn(
                new PaymentGateway.PaymentResult("txn-1", "mock", PaymentGateway.PaymentStatus.APPROVED));
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);

        service.payBooking(10L, "guest-1");

        assertThat(ownerBooking.isPaid()).isFalse();
        assertThat(guestBooking.isPaid()).isTrue();
        assertThat(guestBooking.getPaymentTransactionId()).isEqualTo("txn-1");
        assertThat(booking.getStatusReservation())
                .isEqualTo(br.edu.unipampa.imovato.transacional.enums.StatusReservation.WAITING_PAYMENT);
    }
}

