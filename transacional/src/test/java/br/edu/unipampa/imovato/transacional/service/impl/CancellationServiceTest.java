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
import br.edu.unipampa.imovato.transacional.sender.AccommodationStatusSender;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CancellationServiceTest {

    @Test
    void waitingPaymentCancellationReleasesAccommodationWithoutRefund() throws Exception {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        AccommodationRepository accommodationRepository = mock(AccommodationRepository.class);
        RefundService refundService = mock(RefundService.class);
        AccommodationStatusSender statusSender = mock(AccommodationStatusSender.class);
        Booking booking = booking(StatusReservation.WAITING_PAYMENT, false);
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));

        CancellationService service = new CancellationService(bookingRepository, accommodationRepository,
                refundService, statusSender);

        try (var security = ownerSecurity("owner-1")) {
            Booking canceled = service.request(10L);

            assertThat(canceled.getStatusReservation()).isEqualTo(StatusReservation.CANCELED);
        }

        verify(refundService, org.mockito.Mockito.never()).refundParticipant(any(), any(), any(), any(), any());
        verify(accommodationRepository).save(booking.getAccommodation());
        verify(statusSender).sendStatusUpdate("acc-1", StatusAccommodation.AVAILABLE);
    }

    @Test
    void confirmedCancellationRefundsPaidParticipantsAndMarksBookingCanceled() throws Exception {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        AccommodationRepository accommodationRepository = mock(AccommodationRepository.class);
        RefundService refundService = mock(RefundService.class);
        AccommodationStatusSender statusSender = mock(AccommodationStatusSender.class);
        Booking booking = booking(StatusReservation.CONFIRMED, true);
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));

        CancellationService service = new CancellationService(bookingRepository, accommodationRepository,
                refundService, statusSender);

        try (var security = ownerSecurity("owner-1")) {
            service.request(10L);
            Booking canceled = service.process(10L);

            assertThat(canceled.getStatusReservation()).isEqualTo(StatusReservation.CANCELED);
        }

        verify(refundService).refundParticipant(1L, "10", "guest-1", "payment-1",
                java.math.BigDecimal.valueOf(1000.0));
        assertThat(booking.getAccommodation().getStatus()).isEqualTo(StatusAccommodation.AVAILABLE);
    }

    @Test
    void failedRefundLeavesCancellationRetryable() throws Exception {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        AccommodationRepository accommodationRepository = mock(AccommodationRepository.class);
        RefundService refundService = mock(RefundService.class);
        AccommodationStatusSender statusSender = mock(AccommodationStatusSender.class);
        Booking booking = booking(StatusReservation.CONFIRMED, true);
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        doThrow(new BookingConflictException("Unable to refund all participants"))
                .doNothing().when(refundService).refundParticipant(any(), any(), any(), any(), any());

        CancellationService service = new CancellationService(bookingRepository, accommodationRepository,
                refundService, statusSender);

        try (var security = ownerSecurity("owner-1")) {
            service.request(10L);
            Booking failed = service.process(10L);
            assertThat(failed.getStatusReservation()).isEqualTo(StatusReservation.CANCELLATION_FAILED);

            Booking retried = service.process(10L);
            assertThat(retried.getStatusReservation()).isEqualTo(StatusReservation.CANCELED);
        }
    }

    @Test
    void unrelatedUserCannotRequestCancellation() {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        Booking booking = booking(StatusReservation.CONFIRMED, false);
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        CancellationService service = new CancellationService(bookingRepository,
                mock(AccommodationRepository.class), mock(RefundService.class), mock(AccommodationStatusSender.class));

        assertThatThrownBy(() -> {
            try (var security = ownerSecurity("other-user")) {
                service.request(10L);
            }
        }).isInstanceOf(BookingForbiddenException.class);
    }

    private static Booking booking(StatusReservation status, boolean paid) {
        Accommodation accommodation = new Accommodation();
        accommodation.setId("acc-1");
        accommodation.setPrice(1000.0);
        accommodation.setStatus(StatusAccommodation.RENTED);
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setOwnerId("owner-1");
        booking.setAccommodation(accommodation);
        booking.setStatusReservation(status);
        booking.setInitialDate(LocalDate.now());
        booking.setEndDate(LocalDate.now().plusMonths(1));

        User guest = new User();
        guest.setId("guest-1");
        GuestBooking participant = new GuestBooking();
        participant.setId(1L);
        participant.setGuest(guest);
        participant.setReservation(booking);
        participant.setPaid(paid);
        participant.setPaymentTransactionId(paid ? "payment-1" : null);
        participant.setPaymentAmount(paid ? 1000.0 : null);
        booking.setGuests(List.of(participant));
        return booking;
    }

    private static org.mockito.MockedStatic<SecurityUtil> ownerSecurity(String userId) {
        org.mockito.MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class);
        security.when(SecurityUtil::getAuthenticatedUserId).thenReturn(userId);
        security.when(SecurityUtil::isAuthenticatedAdmin).thenReturn(false);
        return security;
    }
}
