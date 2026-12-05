package br.edu.unipampa.imovato.transacional.repository;

import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface GuestBookingRepository extends JpaRepository<GuestBooking, Long> {
    long countByReservation_Id(Long reservationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from GuestBooking g where g.id = :id")
    java.util.Optional<GuestBooking> findByIdForUpdate(@Param("id") Long id);
}

