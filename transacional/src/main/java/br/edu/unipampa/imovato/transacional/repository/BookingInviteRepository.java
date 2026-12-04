package br.edu.unipampa.imovato.transacional.repository;

import br.edu.unipampa.imovato.transacional.entities.BookingInvite;
import br.edu.unipampa.imovato.transacional.enums.InviteStatus;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingInviteRepository extends JpaRepository<BookingInvite, Long> {
    List<BookingInvite> findByGuest_IdAndStatus(String guestId, InviteStatus status);
    List<BookingInvite> findByGuest_IdAndStatusAndBooking_StatusReservationNot(
            String guestId, InviteStatus status, StatusReservation bookingStatus);
    List<BookingInvite> findByBooking_IdAndGuest_Id(Long bookingId, String guestId);
    List<BookingInvite> findByBooking_Id(Long bookingId);
}
