package br.edu.unipampa.imovato.transacional.mapper;

import br.edu.unipampa.imovato.transacional.dto.AccommodationDetailsDto;
import br.edu.unipampa.imovato.transacional.dto.BookingDto;
import br.edu.unipampa.imovato.transacional.dto.ReservedPropertyDto;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class BookingMapper {

//    public static Booking toEntity(BookingDto dto, Accommodation accommodation, List<GuestBooking> guestBookings) {
//        Booking booking = new Booking();
//        booking.setAccommodation(accommodation);
//        booking.setGuests(guestBookings);
//        booking.setInitialDate(dto.intialDate());
//        booking.setEndDate(dto.endDate());
//        booking.setStatusReservation(StatusReservation.WAITING_PAYMENT);
//        booking.setCreationDate(LocalDateTime.now());
//        booking.setExpiresDate(null);
//        return booking;
//    }

    public static BookingDto toDto(Booking booking) {
        List<String> guestIds = booking.getGuests().stream()
                .map(guestBooking -> guestBooking.getGuest().getId())
                .toList();

        int rentalMonths = (int) ChronoUnit.MONTHS.between(
                booking.getInitialDate(),
                booking.getEndDate()
        );

        return new BookingDto(
                booking.getAccommodation().getId(),
                guestIds,
                rentalMonths
        );
    }

    public static ReservedPropertyDto toReservedPropertyDto(Booking booking, AccommodationDetailsDto accommodationDetails) {
        return new ReservedPropertyDto(
                booking.getId(),
                booking.getAccommodation().getId(),
                booking.getStatusReservation(),
                booking.getInitialDate(),
                booking.getEndDate(),
                accommodationDetails
        );
    }
}
