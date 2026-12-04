package br.edu.unipampa.imovato.transacional.repository;

import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuestBookingRepository extends JpaRepository<GuestBooking, Long> {
    long countByReservation_Id(Long reservationId);
}

