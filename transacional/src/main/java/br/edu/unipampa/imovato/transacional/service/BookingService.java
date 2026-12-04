package br.edu.unipampa.imovato.transacional.service;

import br.edu.unipampa.imovato.transacional.dto.BookingDto;
import br.edu.unipampa.imovato.transacional.dto.ReservedPropertyDto;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteRequestDto;
import br.edu.unipampa.imovato.transacional.dto.BookingInviteResponseDto;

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
}
