package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import br.edu.unipampa.imovato.transacional.entities.Rent;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import br.edu.unipampa.imovato.transacional.config.security.SecurityUtil;
import br.edu.unipampa.imovato.transacional.exceptions.BookingConflictException;
import br.edu.unipampa.imovato.transacional.exceptions.BookingForbiddenException;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import br.edu.unipampa.imovato.transacional.repository.RentRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.response.RentResponse;
import br.edu.unipampa.imovato.transacional.service.RentService;
import br.edu.unipampa.imovato.transacional.utils.ConverterResponse;
import br.edu.unipampa.imovato.transacional.sender.AccommodationStatusSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Log4j2
public class RentServiceImpl implements RentService {

    public static final String PAYMENTS_HAS_SUCCESSFULLY = "Todos os participantes pagaram. Processando check-in...";
    public static final String BOOKING_NOT_FOUND = "Reserva Não Encontrada";
    public static final String GUESTS_HAS_NO_PAYED = "Participantes da reserva que ainda não pagaram";
    public static final String GUEST_PAYMENT_MISSING = "Falta o pagamento do participante : ";
    public static final String CHECKIN_NOT_ALLOWED_FOR_NOT_PAYING = "Checkin não permitido, existem participantes da reserva que ainda não efetuaram o pagamento.";
    public static final String ACCOMMODATION_NOT_FOUND = "Accomodação não encontrada";
    public static final String CHECKIN_OUTSIDE_RENTAL_PERIOD = "Check-in is only allowed during the rental period";
    private final RentRepository rentRepository;
    private final BookingRepository bookingRepository;
    private final AccommodationRepository accommodationRepository;
    private final ConverterResponse converterResponse;
    private final AccommodationStatusSender accommodationStatusSender;

    @Override
    @Transactional
    public RentResponse processCheckin(Long idReservation) {
        var booking = findBooking(idReservation);
        authorizeCheckin(booking);
        if (booking.getStatusReservation() != StatusReservation.CONFIRMED) {
            throw new BookingConflictException("Somente reservas confirmadas podem fazer check-in");
        }
        if (booking.getInitialDate() == null || booking.getEndDate() == null
                || LocalDate.now().isBefore(booking.getInitialDate())
                || LocalDate.now().isAfter(booking.getEndDate())) {
            throw new BookingConflictException(CHECKIN_OUTSIDE_RENTAL_PERIOD);
        }
        if (rentRepository.existsByReservation_Id(idReservation)) {
            throw new BookingConflictException("O check-in desta reserva já foi realizado");
        }
        checkBookingPayment(booking);

        log.info(PAYMENTS_HAS_SUCCESSFULLY);

        var accommodation = findAccommodationInBooking(booking);
        var rent = buildRent(accommodation, booking);
        booking.setStatusReservation(StatusReservation.RENTED);
        rentRepository.save(rent);
        bookingRepository.save(booking);
        accommodationRepository.save(accommodation);
        accommodationStatusSender.sendStatusUpdate(
                accommodation.getId(), StatusAccommodation.RENTED);

        return converterResponse.convertToRentResponse(rent);
    }

    protected Booking findBooking(Long idReservation) {
        return bookingRepository.findByIdForUpdate(idReservation)
                .orElseThrow(() -> new RuntimeException(BOOKING_NOT_FOUND));
    }

    protected void checkBookingPayment(Booking reservation) {
        List<GuestBooking> guestsForBooking = reservation.getGuests();
        if (guestsForBooking == null || guestsForBooking.isEmpty()) {
            throw new BookingConflictException("A reserva não possui participantes");
        }
        List<GuestBooking> notPayed = guestsForBooking.stream().filter(e -> !e.isPaid()).toList();

        if (!notPayed.isEmpty()) {
			log.info("{}", GUESTS_HAS_NO_PAYED);
			log.info("{} count={}", GUEST_PAYMENT_MISSING, notPayed.size());
            throw new RuntimeException(CHECKIN_NOT_ALLOWED_FOR_NOT_PAYING);
        }
    }

    private void authorizeCheckin(Booking booking) {
        if (SecurityUtil.isAuthenticatedAdmin()) {
            return;
        }
        String userId = SecurityUtil.getAuthenticatedUserId();
        boolean participant = booking.getGuests() != null && booking.getGuests().stream()
                .anyMatch(guest -> guest.getGuest() != null
                        && userId.equals(guest.getGuest().getId()));
        if (!participant && !userId.equals(booking.getOwnerId())) {
            throw new BookingForbiddenException("Somente participantes da reserva podem fazer check-in");
        }
    }

    protected Accommodation findAccommodationInBooking(Booking booking) {
        return accommodationRepository.findById(booking.getAccommodation().getId())
                .orElseThrow(() -> new RuntimeException(ACCOMMODATION_NOT_FOUND));
    }

    protected Rent buildRent(Accommodation accommodation, Booking reservation) {
        var rent = Rent.builder()
                .accommodation(accommodation)
                .numUsers(reservation.getGuests().size())
                .reservation(reservation)
                .price(accommodation.getPrice())
                .startDateRent(reservation.getInitialDate())
                .endDateRent(reservation.getEndDate())
                .build();
        accommodation.setStatus(StatusAccommodation.RENTED);

        return rent;
    }
}
