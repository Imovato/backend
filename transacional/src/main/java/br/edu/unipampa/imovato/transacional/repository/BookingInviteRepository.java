package br.edu.unipampa.imovato.transacional.repository;

import br.edu.unipampa.imovato.transacional.entities.BookingInvite;
import br.edu.unipampa.imovato.transacional.enums.InviteStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingInviteRepository extends JpaRepository<BookingInvite, Long> {
    List<BookingInvite> findByGuest_IdAndStatus(String guestId, InviteStatus status);
    List<BookingInvite> findByBooking_Id(Long bookingId);
}
