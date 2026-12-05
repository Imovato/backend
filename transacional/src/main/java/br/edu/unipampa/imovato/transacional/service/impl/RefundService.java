package br.edu.unipampa.imovato.transacional.service.impl;

import br.edu.unipampa.imovato.transacional.entities.GuestBooking;
import br.edu.unipampa.imovato.transacional.exceptions.BookingConflictException;
import br.edu.unipampa.imovato.transacional.repository.GuestBookingRepository;
import br.edu.unipampa.imovato.transacional.service.payment.PaymentGateway;
import br.edu.unipampa.imovato.transacional.service.payment.PaymentGateway.PaymentStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class RefundService {

    private final GuestBookingRepository guestBookingRepository;
    private final PaymentGateway paymentGateway;

    public RefundService(GuestBookingRepository guestBookingRepository, PaymentGateway paymentGateway) {
        this.guestBookingRepository = guestBookingRepository;
        this.paymentGateway = paymentGateway;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void refundParticipant(Long guestBookingId, String bookingId, String guestId,
                                  String paymentTransactionId, BigDecimal amount) {
        GuestBooking participant = guestBookingRepository.findByIdForUpdate(guestBookingId)
                .orElseThrow(() -> new BookingConflictException("Paid participant was not found"));
        if (participant.getRefundTransactionId() != null
                && !participant.getRefundTransactionId().isBlank()) {
            return;
        }

        String idempotencyKey = "booking-" + bookingId
                + "-guest-" + guestId
                + "-payment-" + paymentTransactionId;
        PaymentGateway.RefundResult refund = paymentGateway.refund(
                new PaymentGateway.RefundRequest(
                        paymentTransactionId, bookingId, guestId, amount, idempotencyKey));
        if (refund.status() != PaymentStatus.APPROVED) {
            throw new BookingConflictException("Unable to refund all participants");
        }

        participant.setRefundDate(LocalDateTime.now());
        participant.setRefundTransactionId(refund.transactionId());
        participant.setRefundProvider(refund.provider());
        participant.setRefundAmount(amount.doubleValue());
        guestBookingRepository.save(participant);
    }
}
