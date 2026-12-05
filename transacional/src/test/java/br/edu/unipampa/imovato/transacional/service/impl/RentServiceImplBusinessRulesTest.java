package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.config.security.SecurityUtil;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import br.edu.unipampa.imovato.transacional.entities.User;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import br.edu.unipampa.imovato.transacional.exceptions.BookingConflictException;
import br.edu.unipampa.imovato.transacional.exceptions.BookingForbiddenException;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.repository.RentRepository;
import br.edu.unipampa.imovato.transacional.response.RentResponse;
import br.edu.unipampa.imovato.transacional.sender.AccommodationStatusSender;
import br.edu.unipampa.imovato.transacional.utils.ConverterResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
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

class RentServiceImplBusinessRulesTest {

    @Test
    void checkinCreatesRentAndMarksBookingAndAccommodationRented() {
        RentRepository rentRepository = mock(RentRepository.class);
        BookingRepository bookingRepository = mock(BookingRepository.class);
        AccommodationRepository accommodationRepository = mock(AccommodationRepository.class);
        AccommodationStatusSender statusSender = mock(AccommodationStatusSender.class);
        Booking booking = booking(StatusReservation.CONFIRMED, LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));
        Accommodation accommodation = booking.getAccommodation();
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        when(rentRepository.existsByReservation_Id(10L)).thenReturn(false);
        when(accommodationRepository.findById("acc-1")).thenReturn(Optional.of(accommodation));
        when(rentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(bookingRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        RentServiceImpl service = new RentServiceImpl(rentRepository, bookingRepository,
                accommodationRepository, new ConverterResponse(), statusSender);

        RentResponse response;
        try (var security = authenticatedUser("guest-1")) {
            response = service.processCheckin(10L);
        }

        assertThat(response.accommodation()).isSameAs(accommodation);
        assertThat(booking.getStatusReservation()).isEqualTo(StatusReservation.RENTED);
        assertThat(accommodation.getStatus()).isEqualTo(StatusAccommodation.RENTED);
        verify(statusSender).sendStatusUpdate("acc-1", StatusAccommodation.RENTED);
    }

    @Test
    void checkinRejectsUnconfirmedBooking() {
        RentRepository rentRepository = mock(RentRepository.class);
        BookingRepository bookingRepository = mock(BookingRepository.class);
        Booking booking = booking(StatusReservation.WAITING_PAYMENT, LocalDate.now(), LocalDate.now().plusDays(1));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        RentServiceImpl service = new RentServiceImpl(rentRepository, bookingRepository,
                mock(AccommodationRepository.class), new ConverterResponse(), mock(AccommodationStatusSender.class));

        assertThatThrownBy(() -> {
            try (var security = authenticatedUser("guest-1")) {
                service.processCheckin(10L);
            }
        }).isInstanceOf(BookingConflictException.class)
                .hasMessage("Somente reservas confirmadas podem fazer check-in");
    }

    @Test
    void checkinRejectsCallerOutsideBooking() {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        Booking booking = booking(StatusReservation.CONFIRMED, LocalDate.now(), LocalDate.now().plusDays(1));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        RentServiceImpl service = new RentServiceImpl(mock(RentRepository.class), bookingRepository,
                mock(AccommodationRepository.class), new ConverterResponse(), mock(AccommodationStatusSender.class));

        assertThatThrownBy(() -> {
            try (var security = authenticatedUser("other-user")) {
                service.processCheckin(10L);
            }
        }).isInstanceOf(BookingForbiddenException.class);
    }

    @Test
    void checkinRejectsDuplicateRent() {
        RentRepository rentRepository = mock(RentRepository.class);
        BookingRepository bookingRepository = mock(BookingRepository.class);
        Booking booking = booking(StatusReservation.CONFIRMED, LocalDate.now(), LocalDate.now().plusDays(1));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        when(rentRepository.existsByReservation_Id(10L)).thenReturn(true);
        RentServiceImpl service = new RentServiceImpl(rentRepository, bookingRepository,
                mock(AccommodationRepository.class), new ConverterResponse(), mock(AccommodationStatusSender.class));

        assertThatThrownBy(() -> {
            try (var security = authenticatedUser("guest-1")) {
                service.processCheckin(10L);
            }
        }).isInstanceOf(BookingConflictException.class)
                .hasMessage("O check-in desta reserva já foi realizado");
    }

    @Test
    void checkinRejectsOutsideRentalWindow() {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        Booking booking = booking(StatusReservation.CONFIRMED, LocalDate.now().plusDays(2), LocalDate.now().plusDays(3));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        RentServiceImpl service = new RentServiceImpl(mock(RentRepository.class), bookingRepository,
                mock(AccommodationRepository.class), new ConverterResponse(), mock(AccommodationStatusSender.class));

        assertThatThrownBy(() -> {
            try (var security = authenticatedUser("guest-1")) {
                service.processCheckin(10L);
            }
        }).isInstanceOf(BookingConflictException.class)
                .hasMessage("Check-in is only allowed during the rental period");
    }

    private static Booking booking(StatusReservation status, LocalDate initialDate, LocalDate endDate) {
        Accommodation accommodation = new Accommodation();
        accommodation.setId("acc-1");
        accommodation.setPrice(1000.0);
        accommodation.setStatus(StatusAccommodation.BOOKING);
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setOwnerId("owner-1");
        booking.setAccommodation(accommodation);
        booking.setStatusReservation(status);
        booking.setInitialDate(initialDate);
        booking.setEndDate(endDate);
        User guest = new User();
        guest.setId("guest-1");
        GuestBooking participant = new GuestBooking();
        participant.setGuest(guest);
        participant.setPaid(true);
        participant.setReservation(booking);
        booking.setGuests(List.of(participant));
        return booking;
    }

    private static org.mockito.MockedStatic<SecurityUtil> authenticatedUser(String userId) {
        org.mockito.MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class);
        security.when(SecurityUtil::getAuthenticatedUserId).thenReturn(userId);
        security.when(SecurityUtil::isAuthenticatedAdmin).thenReturn(false);
        return security;
    }
}
