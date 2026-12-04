package br.edu.unipampa.imovato.transacional.repository;

import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    List<Booking> findByStatusReservationAndExpiresDateBefore(StatusReservation statusReservation, LocalDateTime now);

    List<Booking> findDistinctByGuests_Guest_IdAndStatusReservationNot(String userId, StatusReservation statusReservation);

}
