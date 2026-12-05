package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.config.security.SecurityUtil;
import br.edu.unipampa.imovato.transacional.entities.Accommodation;
import br.edu.unipampa.imovato.transacional.entities.Booking;
import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import br.edu.unipampa.imovato.transacional.enums.StatusAccommodation;
import br.edu.unipampa.imovato.transacional.enums.StatusReservation;
import br.edu.unipampa.imovato.transacional.exceptions.BookingConflictException;
import br.edu.unipampa.imovato.transacional.exceptions.BookingForbiddenException;
import br.edu.unipampa.imovato.transacional.repository.AccommodationRepository;
import br.edu.unipampa.imovato.transacional.repository.BookingRepository;
import br.edu.unipampa.imovato.transacional.service.payment.PaymentGateway;
import br.edu.unipampa.imovato.transacional.sender.AccommodationStatusSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Service
public class CancellationService {
    private final BookingRepository bookingRepository;
    private final AccommodationRepository accommodationRepository;
    private final RefundService refundService;
    private final AccommodationStatusSender accommodationStatusSender;

    public CancellationService(BookingRepository bookingRepository,
                               AccommodationRepository accommodationRepository,
                               RefundService refundService,
                               AccommodationStatusSender accommodationStatusSender) {
        this.bookingRepository = bookingRepository;
        this.accommodationRepository = accommodationRepository;
        this.refundService = refundService;
        this.accommodationStatusSender = accommodationStatusSender;
    }

    @Transactional
    public Booking request(Long id) throws Exception {
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new Exception("Booking not found: " + id));
        authorize(booking);

        if (booking.getStatusReservation() == StatusReservation.WAITING_PAYMENT) {
            return cancelWithoutRefund(booking);
        }
        if (booking.getStatusReservation() != StatusReservation.CONFIRMED
                && booking.getStatusReservation() != StatusReservation.CANCELLATION_FAILED
                && booking.getStatusReservation() != StatusReservation.CANCELLATION_PENDING) {
            throw new BookingConflictException("Booking cannot be cancelled in its current state");
        }
        if (booking.getStatusReservation() != StatusReservation.CANCELLATION_PENDING) {
            booking.setStatusReservation(StatusReservation.CANCELLATION_PENDING);
            bookingRepository.save(booking);
        }
        return booking;
    }

    @Transactional
    public Booking process(Long id) throws Exception {
        Booking booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new Exception("Booking not found: " + id));
        if (booking.getStatusReservation() != StatusReservation.CANCELLATION_PENDING
                && booking.getStatusReservation() != StatusReservation.CANCELLATION_FAILED) {
            return booking;
        }

        try {
            if (booking.getGuests() != null) {
                for (GuestBooking participant : booking.getGuests()) {
                    if (!participant.isPaid()
                            || (participant.getRefundTransactionId() != null
                            && !participant.getRefundTransactionId().isBlank())) {
                        continue;
                    }
                    BigDecimal amount = participant.getPaymentAmount() == null
                            ? calculateShareAmount(booking) : BigDecimal.valueOf(participant.getPaymentAmount());
                    refundService.refundParticipant(participant.getId(), String.valueOf(booking.getId()),
                            participant.getGuest().getId(), participant.getPaymentTransactionId(), amount);
                }
            }
            booking.setStatusReservation(StatusReservation.CANCELED);
            bookingRepository.save(booking);
            Accommodation accommodation = booking.getAccommodation();
            accommodation.setStatus(StatusAccommodation.AVAILABLE);
            accommodationRepository.save(accommodation);
            accommodationStatusSender.sendStatusUpdate(accommodation.getId(), StatusAccommodation.AVAILABLE);
        } catch (RuntimeException exception) {
            booking.setStatusReservation(StatusReservation.CANCELLATION_FAILED);
            bookingRepository.save(booking);
        }
        return booking;
    }

    private Booking cancelWithoutRefund(Booking booking) {
        booking.setStatusReservation(StatusReservation.CANCELED);
        bookingRepository.save(booking);
        Accommodation accommodation = booking.getAccommodation();
        accommodation.setStatus(StatusAccommodation.AVAILABLE);
        accommodationRepository.save(accommodation);
        accommodationStatusSender.sendStatusUpdate(accommodation.getId(), StatusAccommodation.AVAILABLE);
        return booking;
    }

    private void authorize(Booking booking) {
        if (!SecurityUtil.isAuthenticatedAdmin()
                && !SecurityUtil.getAuthenticatedUserId().equals(booking.getOwnerId())) {
            throw new BookingForbiddenException("Only the booking owner or an administrator can cancel it");
        }
    }

    private BigDecimal calculateShareAmount(Booking booking) {
        int count = booking.getGuests() == null ? 0 : booking.getGuests().size();
        if (count == 0 || booking.getAccommodation().getPrice() == null) {
            return BigDecimal.ZERO;
        }
        long months = Math.max(1, ChronoUnit.MONTHS.between(booking.getInitialDate(), booking.getEndDate()));
        return BigDecimal.valueOf(booking.getAccommodation().getPrice())
                .multiply(BigDecimal.valueOf(months))
                .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
}
