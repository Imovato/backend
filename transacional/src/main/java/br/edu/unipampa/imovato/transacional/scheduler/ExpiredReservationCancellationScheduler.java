package br.edu.unipampa.imovato.transacional.scheduler;

import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import br.edu.unipampa.imovato.transacional.sender.AccommodationStatusSender;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Log4j2
public class ExpiredReservationCancellationScheduler {

    private final BookingRepository repository;
    private final AccommodationRepository accommodationRepository;
    private final AccommodationStatusSender accommodationStatusSender;

    public ExpiredReservationCancellationScheduler(
            BookingRepository repository,
            AccommodationRepository accommodationRepository,
            AccommodationStatusSender accommodationStatusSender) {
        this.repository = repository;
        this.accommodationRepository = accommodationRepository;
        this.accommodationStatusSender = accommodationStatusSender;
    }

    @Scheduled(fixedDelayString = "${booking.expiration-scan-delay-ms:60000}")
    @Transactional
    public void cancelExpiredReservationsWithoutPayment() {

        LocalDateTime now = LocalDateTime.now();
        List<Booking> expires = repository.findByStatusReservationAndExpiresDateLessThanEqual(
                StatusReservation.WAITING_PAYMENT, now);

        for (Booking reservation : expires) {
            reservation.setStatusReservation(StatusReservation.CANCELED);
            repository.save(reservation);

			var accommodation = reservation.getAccommodation();
			accommodation.setStatus(StatusAccommodation.AVAILABLE);
			accommodationRepository.save(accommodation);
			accommodationStatusSender.sendStatusUpdate(
					accommodation.getId(),
					StatusAccommodation.AVAILABLE
			);

			log.info("Reservation canceled because payment expired");
        }
    }
}
