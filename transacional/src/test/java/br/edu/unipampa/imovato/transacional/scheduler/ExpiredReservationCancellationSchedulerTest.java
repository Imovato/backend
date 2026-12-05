package br.edu.unipampa.imovato.transacional.scheduler;

import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.sender.AccommodationStatusSender;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExpiredReservationCancellationSchedulerTest {

    @Test
    void cancelsExpiredWaitingPaymentBookingsAndReleasesAccommodation() {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        AccommodationRepository accommodationRepository = mock(AccommodationRepository.class);
        AccommodationStatusSender statusSender = mock(AccommodationStatusSender.class);
        Accommodation accommodation = new Accommodation();
        accommodation.setId("acc-1");
        accommodation.setStatus(StatusAccommodation.BOOKING);
        Booking booking = new Booking();
        booking.setAccommodation(accommodation);
        booking.setStatusReservation(StatusReservation.WAITING_PAYMENT);
        booking.setExpiresDate(LocalDateTime.now().minusMinutes(1));
        when(bookingRepository.findByStatusReservationAndExpiresDateLessThanEqual(
                any(StatusReservation.class), any(LocalDateTime.class))).thenReturn(List.of(booking));

        ExpiredReservationCancellationScheduler scheduler = new ExpiredReservationCancellationScheduler(
                bookingRepository, accommodationRepository, statusSender);

        scheduler.cancelExpiredReservationsWithoutPayment();

        assertThat(booking.getStatusReservation()).isEqualTo(StatusReservation.CANCELED);
        assertThat(accommodation.getStatus()).isEqualTo(StatusAccommodation.AVAILABLE);
        verify(bookingRepository).save(booking);
        verify(accommodationRepository).save(accommodation);
        verify(statusSender).sendStatusUpdate("acc-1", StatusAccommodation.AVAILABLE);
    }
}
