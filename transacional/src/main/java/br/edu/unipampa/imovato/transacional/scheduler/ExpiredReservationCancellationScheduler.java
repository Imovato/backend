package br.edu.unipampa.imovato.transacional.scheduler;

import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Log4j2
public class ExpiredReservationCancellationScheduler {

    private final BookingRepository repository;

    public ExpiredReservationCancellationScheduler(BookingRepository repository) {
        this.repository = repository;
    }

    @Scheduled
    public void cancelExpiredReservationsWithoutPayment() {

        LocalDateTime now = LocalDateTime.now();
        List<Booking> expires = repository.findByStatusReservationAndExpiresDateBefore(StatusReservation.WAITING_PAYMENT, now);

        for (Booking reservation : expires) {
            reservation.setStatusReservation(StatusReservation.CANCELED);
            repository.save(reservation);

			log.info("Reservation {} was canceled because payment expired.", reservation.getId());
        }
    }
}
