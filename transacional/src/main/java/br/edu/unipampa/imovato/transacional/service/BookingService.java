package br.edu.unipampa.imovato.transacional.service;

import br.edu.unipampa.imovato.transacional.dto.BookingDto;
import br.edu.unipampa.imovato.transacional.dto.ReservedPropertyDto;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteRequestDto;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteResponseDto;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingDetailDto;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingFilter;
import br.edu.unipampa.imovato.transacional.dto.AdminBookingSummaryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;


public interface BookingService {
    Booking createBooking(BookingDto request);

    Booking createBooking(BookingDto request, String ownerId);

    Booking getBookingById(Long id) throws Exception;
    Booking cancelBooking(Long id) throws Exception;

    Booking updateBooking(Booking request) throws Exception;

    BookingDto payBooking(Long bookingId, String userId) throws Exception;

    List<ReservedPropertyDto> getReservedPropertiesByUser(String userId) throws Exception;

    BookingInviteResponseDto createBookingInvite(Long bookingId, BookingInviteRequestDto request) throws Exception;

    List<BookingInviteResponseDto> getBookingInvites(Long bookingId) throws Exception;

    long getGuestCountByReservationId(Long reservationId) throws Exception;

    Page<AdminBookingSummaryDto> findForAdministration(AdminBookingFilter filter, Pageable pageable);

    AdminBookingDetailDto getForAdministration(Long id) throws Exception;
}
